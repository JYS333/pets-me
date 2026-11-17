package com.ruoyi.pets.service.media;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.ruoyi.pets.config.PetsProperties;
import com.ruoyi.pets.domain.PetsErrorCode;
import com.ruoyi.pets.domain.entity.MediaCleanupTask;
import com.ruoyi.pets.domain.entity.MediaFile;
import com.ruoyi.pets.domain.result.CommunityResponses.MediaView;
import com.ruoyi.pets.exception.PetsBusinessException;
import com.ruoyi.pets.mapper.MediaCleanupTaskMapper;
import com.ruoyi.pets.mapper.MediaFileMapper;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HexFormat;
import java.util.Set;
import java.util.UUID;
import javax.imageio.ImageIO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

/**
 * 本地媒体存储：上传、发布、临时文件过期清理与物理删除重试。
 *
 * <p>一期图片保存在服务器本地目录，业务库只保存可信关联键与展示快照；
 * 后续切换 OSS 时只需替换 {@link #store} 与 {@link #deleteObject}。</p>
 */
@Service
public class MediaStorageService
{
    private static final Logger LOG = LoggerFactory.getLogger(MediaStorageService.class);

    private static final Set<String> ALLOWED_MIME = Set.of(
            "image/jpeg", "image/png", "image/webp", "image/gif");
    private static final DateTimeFormatter FOLDER = DateTimeFormatter.ofPattern("yyyy/MM");

    private final MediaFileMapper mediaFileMapper;
    private final MediaCleanupTaskMapper cleanupTaskMapper;
    private final PetsProperties properties;

    public MediaStorageService(
            MediaFileMapper mediaFileMapper,
            MediaCleanupTaskMapper cleanupTaskMapper,
            PetsProperties properties)
    {
        this.mediaFileMapper = mediaFileMapper;
        this.cleanupTaskMapper = cleanupTaskMapper;
        this.properties = properties;
    }

    @Transactional
    public MediaView upload(long userId, MultipartFile file)
    {
        if (file == null || file.isEmpty())
        {
            throw invalid("图片不能为空");
        }
        if (file.getSize() > properties.getMedia().getMaxFileSize())
        {
            throw invalid("图片超过大小限制");
        }
        String mime = file.getContentType();
        if (mime == null || !ALLOWED_MIME.contains(mime))
        {
            throw invalid("只支持 jpg/png/webp/gif 图片");
        }

        byte[] bytes;
        try (InputStream input = file.getInputStream())
        {
            bytes = input.readAllBytes();
        }
        catch (IOException e)
        {
            throw invalid("图片读取失败");
        }
        BufferedImage image;
        try
        {
            image = ImageIO.read(new java.io.ByteArrayInputStream(bytes));
        }
        catch (IOException e)
        {
            throw invalid("图片解析失败");
        }
        if (image == null)
        {
            throw invalid("图片格式不受支持");
        }
        long pixels = (long) image.getWidth() * image.getHeight();
        if (pixels > properties.getMedia().getMaxPixels())
        {
            throw invalid("图片像素过大");
        }

        String extension = switch (mime)
        {
            case "image/png" -> ".png";
            case "image/webp" -> ".webp";
            case "image/gif" -> ".gif";
            default -> ".jpg";
        };
        String objectKey = LocalDate.now().format(FOLDER) + "/" + UUID.randomUUID() + extension;
        store(objectKey, bytes);

        LocalDateTime now = LocalDateTime.now();
        MediaFile entity = new MediaFile();
        entity.setOwnerUserId(userId);
        entity.setStorageType("local");
        entity.setObjectKey(objectKey);
        entity.setUrl(publicUrl(objectKey));
        entity.setMime(mime);
        entity.setSize((long) bytes.length);
        entity.setWidth(image.getWidth());
        entity.setHeight(image.getHeight());
        entity.setSha256(sha256(bytes));
        entity.setStatus("temporary");
        entity.setCreatedBy(userId);
        entity.setUpdatedBy(userId);
        entity.setCreatedAt(now);
        entity.setUpdatedAt(now);
        entity.setExpiresAt(now.plusHours(properties.getMedia().getTemporaryHours()));
        mediaFileMapper.insert(entity);

        return new MediaView(
                Long.toString(entity.getId()),
                entity.getUrl(),
                entity.getWidth(),
                entity.getHeight(),
                entity.getMime(),
                entity.getSize(),
                entity.getStatus());
    }

    /** 业务关联成功时把临时文件转为已发布。 */
    @Transactional
    public void publish(Long fileId)
    {
        if (fileId == null)
        {
            return;
        }
        MediaFile file = mediaFileMapper.selectById(fileId);
        if (file == null || !"temporary".equals(file.getStatus()))
        {
            return;
        }
        file.setStatus("published");
        file.setExpiresAt(null);
        file.setUpdatedAt(LocalDateTime.now());
        mediaFileMapper.updateById(file);
    }

    /** 业务删除后标记媒体为 rejected，并登记物理删除任务。 */
    @Transactional
    public void deleteMedia(Long fileId)
    {
        if (fileId == null)
        {
            return;
        }
        MediaFile file = mediaFileMapper.selectById(fileId);
        if (file == null)
        {
            return;
        }
        file.setStatus("rejected");
        file.setUpdatedAt(LocalDateTime.now());
        mediaFileMapper.updateById(file);
        enqueueCleanup(file.getStorageType(), file.getObjectKey());
    }

    /**
     * 业务解绑后按引用计数回收媒体：仍被其他业务引用时保留，不再被引用才登记清理。
     *
     * @return 是否进入清理流程
     */
    @Transactional
    public boolean releaseIfUnreferenced(Long fileId)
    {
        if (fileId == null)
        {
            return false;
        }
        MediaFile file = mediaFileMapper.selectById(fileId);
        if (file == null)
        {
            return false;
        }
        if (mediaFileMapper.countReferences(fileId) > 0)
        {
            return false;
        }
        file.setStatus("rejected");
        file.setUpdatedAt(LocalDateTime.now());
        mediaFileMapper.updateById(file);
        enqueueCleanup(file.getStorageType(), file.getObjectKey());
        return true;
    }

    /** 清理过期临时文件，返回登记数量。 */
    @Transactional
    public int cleanupExpiredTemporary()
    {
        LocalDateTime now = LocalDateTime.now();
        var expired = mediaFileMapper.selectList(new LambdaQueryWrapper<MediaFile>()
                .eq(MediaFile::getStatus, "temporary")
                .isNotNull(MediaFile::getExpiresAt)
                .lt(MediaFile::getExpiresAt, now));
        int queued = 0;
        for (MediaFile file : expired)
        {
            file.setStatus("rejected");
            file.setUpdatedAt(now);
            mediaFileMapper.updateById(file);
            enqueueCleanup(file.getStorageType(), file.getObjectKey());
            queued++;
        }
        return queued;
    }

    /** 重试物理删除未成功的任务。 */
    @Transactional
    public int retryCleanup()
    {
        var tasks = cleanupTaskMapper.selectList(new LambdaQueryWrapper<MediaCleanupTask>()
                .in(MediaCleanupTask::getStatus, "pending", "failed")
                .lt(MediaCleanupTask::getRetryCount, properties.getMedia().getCleanupMaxRetry())
                .orderByAsc(MediaCleanupTask::getId)
                .last("LIMIT 50"));
        int done = 0;
        for (MediaCleanupTask task : tasks)
        {
            try
            {
                deleteObject(task.getObjectKey());
                task.setStatus("done");
                task.setLastError(null);
                done++;
            }
            catch (RuntimeException e)
            {
                task.setStatus("failed");
                task.setRetryCount(task.getRetryCount() == null ? 1 : task.getRetryCount() + 1);
                task.setLastError(trimError(e.getMessage()));
                LOG.warn("媒体清理失败：{}", task.getObjectKey());
            }
            task.setUpdatedAt(LocalDateTime.now());
            cleanupTaskMapper.updateById(task);
        }
        return done;
    }

    // ------------------------------------------------------------------ 存储实现

    private void store(String objectKey, byte[] bytes)
    {
        Path target = rootPath().resolve(objectKey);
        try
        {
            Files.createDirectories(target.getParent());
            Files.write(target, bytes);
        }
        catch (IOException e)
        {
            throw new PetsBusinessException(PetsErrorCode.INTERNAL_ERROR, "图片保存失败", e);
        }
    }

    private void deleteObject(String objectKey)
    {
        if (objectKey == null || objectKey.isBlank())
        {
            return;
        }
        Path target = rootPath().resolve(objectKey);
        try
        {
            Files.deleteIfExists(target);
        }
        catch (IOException e)
        {
            throw new PetsBusinessException(PetsErrorCode.INTERNAL_ERROR, "图片删除失败", e);
        }
    }

    private void enqueueCleanup(String storageType, String objectKey)
    {
        if (objectKey == null || objectKey.isBlank())
        {
            return;
        }
        long exists = cleanupTaskMapper.selectCount(new LambdaQueryWrapper<MediaCleanupTask>()
                .eq(MediaCleanupTask::getObjectKey, objectKey));
        if (exists > 0)
        {
            return;
        }
        MediaCleanupTask task = new MediaCleanupTask();
        task.setStorageType(storageType == null ? "local" : storageType);
        task.setObjectKey(objectKey);
        task.setStatus("pending");
        task.setRetryCount(0);
        task.setCreatedAt(LocalDateTime.now());
        task.setUpdatedAt(LocalDateTime.now());
        cleanupTaskMapper.insert(task);
    }

    private Path rootPath()
    {
        return Paths.get(properties.getMedia().getLocalRoot()).toAbsolutePath().normalize();
    }

    private String publicUrl(String objectKey)
    {
        String base = properties.getMedia().getPublicBaseUrl();
        String trimmed = base.endsWith("/") ? base.substring(0, base.length() - 1) : base;
        return trimmed + "/media/" + objectKey;
    }

    private String sha256(byte[] bytes)
    {
        try
        {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(bytes));
        }
        catch (NoSuchAlgorithmException e)
        {
            throw new PetsBusinessException(PetsErrorCode.INTERNAL_ERROR, "摘要计算失败", e);
        }
    }

    private String trimError(String message)
    {
        if (message == null)
        {
            return "未知错误";
        }
        return message.length() <= 500 ? message : message.substring(0, 500);
    }

    private PetsBusinessException invalid(String message)
    {
        return new PetsBusinessException(PetsErrorCode.INVALID_MEDIA, message);
    }
}
