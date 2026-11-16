package com.ruoyi.pets.service.media;

import com.ruoyi.pets.config.PetsProperties;
import com.ruoyi.pets.domain.PetsErrorCode;
import com.ruoyi.pets.domain.entity.MediaCleanupTask;
import com.ruoyi.pets.domain.entity.MediaFile;
import com.ruoyi.pets.domain.result.CommunityResponses.Media;
import com.ruoyi.pets.exception.PetsBusinessException;
import com.ruoyi.pets.mapper.MediaCleanupTaskMapper;
import com.ruoyi.pets.mapper.MediaFileMapper;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HexFormat;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class MediaStorageService
{
    private static final Logger LOG = LoggerFactory.getLogger(MediaStorageService.class);
    private static final DateTimeFormatter MONTH_PATH = DateTimeFormatter.ofPattern("yyyy/MM");

    private final PetsProperties properties;
    private final MediaFileMapper mediaFileMapper;
    private final MediaCleanupTaskMapper cleanupTaskMapper;

    public MediaStorageService(
            PetsProperties properties,
            MediaFileMapper mediaFileMapper,
            MediaCleanupTaskMapper cleanupTaskMapper)
    {
        this.properties = properties;
        this.mediaFileMapper = mediaFileMapper;
        this.cleanupTaskMapper = cleanupTaskMapper;
    }

    public Media upload(long userId, MultipartFile file)
    {
        if (file == null || file.isEmpty())
        {
            throw invalid("请选择图片");
        }
        if (file.getSize() > properties.getMedia().getMaxFileSize())
        {
            throw invalid("图片大小超过限制");
        }

        String format;
        BufferedImage source;
        try (InputStream input = file.getInputStream();
             ImageInputStream imageInput = ImageIO.createImageInputStream(input))
        {
            if (imageInput == null)
            {
                throw invalid("无法识别图片格式");
            }
            Iterator<ImageReader> readers = ImageIO.getImageReaders(imageInput);
            if (!readers.hasNext())
            {
                throw invalid("仅支持 JPEG、PNG、WebP 图片");
            }
            ImageReader reader = readers.next();
            format = normalizeFormat(reader.getFormatName());
            reader.setInput(imageInput, true, true);
            source = reader.read(0);
            reader.dispose();
        }
        catch (IOException e)
        {
            throw new PetsBusinessException(
                    PetsErrorCode.INVALID_MEDIA, "图片读取失败", e);
        }

        validateDimensions(source);
        String outputFormat = "webp".equals(format) ? "png" : format;
        String extension = "jpeg".equals(outputFormat) ? "jpg" : outputFormat;
        String objectKey = LocalDate.now().format(MONTH_PATH)
                + "/" + UUID.randomUUID() + "." + extension;
        Path target = resolveObjectPath(objectKey);
        try
        {
            Files.createDirectories(target.getParent());
            if (!ImageIO.write(normalizeImage(source, outputFormat), outputFormat, target.toFile()))
            {
                throw new IOException("no image writer");
            }
        }
        catch (IOException e)
        {
            throw new PetsBusinessException(
                    PetsErrorCode.INTERNAL_ERROR, "图片保存失败", e);
        }

        LocalDateTime now = LocalDateTime.now();
        MediaFile entity = new MediaFile();
        entity.setOwnerUserId(userId);
        entity.setStorageType("local");
        entity.setObjectKey(objectKey);
        entity.setUrl(publicUrl(objectKey));
        entity.setMime("jpeg".equals(outputFormat)
                ? "image/jpeg" : "image/" + outputFormat);
        try
        {
            entity.setSize(Files.size(target));
        }
        catch (IOException e)
        {
            entity.setSize(file.getSize());
        }
        entity.setWidth(source.getWidth());
        entity.setHeight(source.getHeight());
        entity.setSha256(sha256(target));
        entity.setStatus("temporary");
        entity.setCreatedAt(now);
        entity.setExpiresAt(now.plusHours(properties.getMedia().getTemporaryHours()));
        try
        {
            mediaFileMapper.insert(entity);
        }
        catch (RuntimeException e)
        {
            deleteQuietly(target);
            throw e;
        }
        return toResponse(entity);
    }

    public MediaFile requireOwnedFile(long userId, long fileId)
    {
        MediaFile file = mediaFileMapper.selectById(fileId);
        if (file == null || !Long.valueOf(userId).equals(file.getOwnerUserId()))
        {
            throw invalid("图片不存在或不属于当前用户");
        }
        if (!"temporary".equals(file.getStatus()) && !"published".equals(file.getStatus()))
        {
            throw invalid("图片状态不可用");
        }
        return file;
    }

    public Media toResponse(MediaFile file)
    {
        return new Media(
                Long.toString(file.getId()),
                file.getUrl(),
                file.getWidth(),
                file.getHeight(),
                file.getMime(),
                file.getSize(),
                file.getStatus());
    }

    public boolean queueCleanup(List<String> objectKeys)
    {
        boolean pending = false;
        for (String objectKey : objectKeys)
        {
            if (objectKey == null || objectKey.isBlank())
            {
                continue;
            }
            MediaCleanupTask task = new MediaCleanupTask();
            task.setStorageType("local");
            task.setObjectKey(objectKey);
            task.setStatus("pending");
            task.setRetryCount(0);
            task.setCreatedAt(LocalDateTime.now());
            task.setUpdatedAt(LocalDateTime.now());
            try
            {
                cleanupTaskMapper.insert(task);
                pending = true;
            }
            catch (DuplicateKeyException ignored)
            {
                pending = true;
            }
        }
        return pending;
    }

    public int retryPending(int limit)
    {
        int processed = 0;
        for (MediaCleanupTask task : cleanupTaskMapper.selectList(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<MediaCleanupTask>()
                        .in(MediaCleanupTask::getStatus, "pending", "failed")
                        .lt(MediaCleanupTask::getRetryCount, properties.getMedia().getCleanupMaxRetry())
                        .orderByAsc(MediaCleanupTask::getId)
                        .last("LIMIT " + Math.max(1, Math.min(200, limit)))))
        {
            processed++;
            try
            {
                Files.deleteIfExists(resolveObjectPath(task.getObjectKey()));
                task.setStatus("done");
                task.setLastError(null);
            }
            catch (IOException | PetsBusinessException e)
            {
                task.setRetryCount(task.getRetryCount() + 1);
                task.setStatus(task.getRetryCount() >= properties.getMedia().getCleanupMaxRetry()
                        ? "failed" : "pending");
                task.setLastError(safeError(e));
                LOG.warn("媒体清理失败, taskId={}", task.getId());
            }
            task.setUpdatedAt(LocalDateTime.now());
            cleanupTaskMapper.updateById(task);
        }
        return processed;
    }

    public Path resolveObjectPath(String objectKey)
    {
        Path root = Path.of(properties.getMedia().getLocalRoot()).toAbsolutePath().normalize();
        Path target = root.resolve(objectKey).normalize();
        if (!target.startsWith(root))
        {
            throw invalid("媒体路径无效");
        }
        return target;
    }

    private String publicUrl(String objectKey)
    {
        return properties.getMedia().getPublicBaseUrl().replaceAll("/+$", "")
                + "/media/" + objectKey;
    }

    private String normalizeFormat(String format)
    {
        String normalized = format.toLowerCase(Locale.ROOT);
        if ("jpg".equals(normalized) || "jpeg".equals(normalized))
        {
            return "jpeg";
        }
        if ("png".equals(normalized) || "webp".equals(normalized))
        {
            return normalized;
        }
        throw invalid("仅支持 JPEG、PNG、WebP 图片");
    }

    private void validateDimensions(BufferedImage image)
    {
        long pixels = (long) image.getWidth() * image.getHeight();
        if (image.getWidth() < 1 || image.getHeight() < 1
                || pixels > properties.getMedia().getMaxPixels())
        {
            throw invalid("图片尺寸无效");
        }
    }

    private BufferedImage normalizeImage(BufferedImage source, String format)
    {
        int type = "jpeg".equals(format)
                ? BufferedImage.TYPE_INT_RGB : BufferedImage.TYPE_INT_ARGB;
        BufferedImage output = new BufferedImage(source.getWidth(), source.getHeight(), type);
        Graphics2D graphics = output.createGraphics();
        try
        {
            if ("jpeg".equals(format))
            {
                graphics.setColor(java.awt.Color.WHITE);
                graphics.fillRect(0, 0, source.getWidth(), source.getHeight());
            }
            graphics.drawImage(source, 0, 0, null);
        }
        finally
        {
            graphics.dispose();
        }
        return output;
    }

    private String sha256(Path file)
    {
        try (InputStream input = Files.newInputStream(file))
        {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(input.readAllBytes()));
        }
        catch (Exception e)
        {
            throw new PetsBusinessException(
                    PetsErrorCode.INTERNAL_ERROR, "图片校验失败", e);
        }
    }

    private PetsBusinessException invalid(String message)
    {
        return new PetsBusinessException(PetsErrorCode.INVALID_MEDIA, message);
    }

    private String safeError(Exception e)
    {
        String message = e.getMessage();
        return message == null ? e.getClass().getSimpleName()
                : message.substring(0, Math.min(500, message.length()));
    }

    private void deleteQuietly(Path path)
    {
        try
        {
            Files.deleteIfExists(path);
        }
        catch (IOException ignored)
        {
            LOG.warn("回滚媒体文件失败");
        }
    }
}
