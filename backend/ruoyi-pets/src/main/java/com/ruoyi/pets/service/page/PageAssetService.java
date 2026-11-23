package com.ruoyi.pets.service.page;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.ruoyi.pets.domain.PetsErrorCode;
import com.ruoyi.pets.domain.entity.MediaFile;
import com.ruoyi.pets.domain.entity.PageAsset;
import com.ruoyi.pets.domain.result.CommunityResponses.PageResult;
import com.ruoyi.pets.domain.result.PageAssetResponses.AdminPageAsset;
import com.ruoyi.pets.domain.result.PageAssetResponses.PageAssetGroup;
import com.ruoyi.pets.domain.result.PageAssetResponses.PageAssetImage;
import com.ruoyi.pets.domain.result.PageAssetResponses.PageAssetKeySummary;
import com.ruoyi.pets.exception.PetsBusinessException;
import com.ruoyi.pets.mapper.MediaFileMapper;
import com.ruoyi.pets.mapper.PageAssetMapper;
import com.ruoyi.pets.service.media.MediaStorageService;
import com.ruoyi.pets.support.TimeSupport;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 页面图片配置：小程序按 key 取图，管理端维护。
 *
 * <p>一个 key 可以配置一张或多张图片（分享图通常一张，Banner 可多张）。图片地址、宽高一律取
 * `media_files` 的上传解析结果，不接受客户端传入；删除配置时按引用计数回收媒体文件。</p>
 */
@Service
public class PageAssetService
{
    /** 与数据库 CHECK 约束保持一致。 */
    private static final Pattern KEY_PATTERN = Pattern.compile("^[a-z0-9][a-z0-9-]{0,63}$");
    private static final int MAX_KEYS_PER_QUERY = 20;
    private static final int MAX_PAGE_SIZE = 100;
    private static final int MAX_TITLE = 64;
    private static final int MAX_REMARK = 200;

    private final PageAssetMapper pageAssetMapper;
    private final MediaFileMapper mediaFileMapper;
    private final MediaStorageService mediaStorageService;

    public PageAssetService(
            PageAssetMapper pageAssetMapper,
            MediaFileMapper mediaFileMapper,
            MediaStorageService mediaStorageService)
    {
        this.pageAssetMapper = pageAssetMapper;
        this.mediaFileMapper = mediaFileMapper;
        this.mediaStorageService = mediaStorageService;
    }

    // ------------------------------------------------------------------ 小程序读

    /**
     * 按 key 批量取图（匿名可访问）。
     *
     * @param keys 页面资源键，最多 {@value #MAX_KEYS_PER_QUERY} 个；每个 key 都以空列表返回，便于前端直接取值
     * @return 按传入顺序排列的图片组，只含已启用的图片
     */
    public List<PageAssetGroup> resolve(List<String> keys)
    {
        List<String> normalizedKeys = normalizeKeys(keys);
        if (normalizedKeys.isEmpty())
        {
            throw new PetsBusinessException(PetsErrorCode.INVALID_ARGUMENT, "至少需要一个页面配置 key");
        }
        List<PageAsset> rows = pageAssetMapper.selectList(new LambdaQueryWrapper<PageAsset>()
                .in(PageAsset::getAssetKey, normalizedKeys)
                .eq(PageAsset::getEnabled, true)
                .orderByAsc(PageAsset::getSortOrder)
                .orderByAsc(PageAsset::getId));
        Map<String, List<PageAssetImage>> grouped = new LinkedHashMap<>();
        for (String key : normalizedKeys)
        {
            grouped.put(key, new ArrayList<>());
        }
        for (PageAsset row : rows)
        {
            List<PageAssetImage> images = grouped.get(row.getAssetKey());
            if (images != null)
            {
                images.add(toImage(row));
            }
        }
        List<PageAssetGroup> groups = new ArrayList<>(grouped.size());
        grouped.forEach((key, images) -> groups.add(new PageAssetGroup(key, List.copyOf(images))));
        return groups;
    }

    // ------------------------------------------------------------------ 管理端

    public PageResult<AdminPageAsset> list(String assetKey, Boolean enabled, String keyword, int page, int pageSize)
    {
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(pageSize, 1), MAX_PAGE_SIZE);
        LambdaQueryWrapper<PageAsset> query = new LambdaQueryWrapper<>();
        if (assetKey != null && !assetKey.isBlank())
        {
            String key = assetKey.trim().toLowerCase(Locale.ROOT);
            if (!KEY_PATTERN.matcher(key).matches())
            {
                throw new PetsBusinessException(PetsErrorCode.INVALID_ARGUMENT,
                        "key 只能使用小写字母、数字和短横线");
            }
            query.eq(PageAsset::getAssetKey, key);
        }
        if (enabled != null)
        {
            query.eq(PageAsset::getEnabled, enabled);
        }
        if (keyword != null && !keyword.isBlank())
        {
            String value = keyword.trim();
            query.and(wrapper -> wrapper.like(PageAsset::getTitle, value)
                    .or().like(PageAsset::getRemark, value)
                    .or().like(PageAsset::getAssetKey, value));
        }
        query.orderByAsc(PageAsset::getAssetKey)
                .orderByAsc(PageAsset::getSortOrder)
                .orderByAsc(PageAsset::getId);
        long total = pageAssetMapper.selectCount(query);
        List<AdminPageAsset> items = pageAssetMapper.selectList(query
                        .last("LIMIT " + safeSize + " OFFSET " + (safePage - 1) * safeSize))
                .stream()
                .map(this::toAdminView)
                .toList();
        return PageResult.of(items, safePage, safeSize, total);
    }

    public AdminPageAsset get(long id)
    {
        return toAdminView(requireAsset(id));
    }

    /** 配置键概览：管理端下拉与「哪些 key 有图」的快速判断。 */
    public List<PageAssetKeySummary> keySummaries()
    {
        List<PageAsset> rows = pageAssetMapper.selectList(new LambdaQueryWrapper<PageAsset>()
                .orderByAsc(PageAsset::getAssetKey));
        Map<String, long[]> counters = new LinkedHashMap<>();
        for (PageAsset row : rows)
        {
            long[] counter = counters.computeIfAbsent(row.getAssetKey(), key -> new long[2]);
            counter[0]++;
            if (Boolean.TRUE.equals(row.getEnabled()))
            {
                counter[1]++;
            }
        }
        List<PageAssetKeySummary> summaries = new ArrayList<>(counters.size());
        counters.forEach((key, counter) -> summaries.add(
                new PageAssetKeySummary(key, counter[0], counter[1])));
        return summaries;
    }

    /**
     * 新增配置：图片必须是当前管理员上传且已发布的媒体文件。
     */
    @Transactional
    public AdminPageAsset add(
            long operatorId,
            String assetKey,
            String fileId,
            String title,
            Integer sortOrder,
            Boolean enabled,
            String remark)
    {
        String key = requireKey(assetKey);
        long mediaFileId = parseFileId(fileId);
        MediaFile file = mediaFileMapper.selectById(mediaFileId);
        if (file == null)
        {
            throw new PetsBusinessException(PetsErrorCode.INVALID_MEDIA, "图片不存在");
        }
        long exists = pageAssetMapper.selectCount(new LambdaQueryWrapper<PageAsset>()
                .eq(PageAsset::getAssetKey, key)
                .eq(PageAsset::getMediaFileId, mediaFileId));
        if (exists > 0)
        {
            throw new PetsBusinessException(PetsErrorCode.INVALID_ARGUMENT, "该图片已配置在这个 key 下");
        }
        mediaStorageService.publish(mediaFileId);

        LocalDateTime now = LocalDateTime.now();
        PageAsset asset = new PageAsset();
        asset.setAssetKey(key);
        asset.setMediaFileId(mediaFileId);
        asset.setUrl(file.getUrl());
        asset.setWidth(file.getWidth() == null ? 0 : file.getWidth());
        asset.setHeight(file.getHeight() == null ? 0 : file.getHeight());
        asset.setTitle(truncate(title, MAX_TITLE));
        asset.setSortOrder(sortOrder == null ? 0 : sortOrder);
        asset.setEnabled(!Boolean.FALSE.equals(enabled));
        asset.setRemark(truncate(remark, MAX_REMARK));
        asset.setCreatedBy(operatorId);
        asset.setUpdatedBy(operatorId);
        asset.setCreatedAt(now);
        asset.setUpdatedAt(now);
        pageAssetMapper.insert(asset);
        return toAdminView(asset);
    }

    /**
     * 修改配置：只允许改 key、排序、标题、启用状态与备注，图片本身通过删除后重新上传更换。
     */
    @Transactional
    public AdminPageAsset update(
            long operatorId,
            long id,
            String assetKey,
            String title,
            Integer sortOrder,
            Boolean enabled,
            String remark)
    {
        PageAsset asset = requireAsset(id);
        if (assetKey != null && !assetKey.isBlank())
        {
            String key = requireKey(assetKey);
            if (!key.equals(asset.getAssetKey()))
            {
                long exists = pageAssetMapper.selectCount(new LambdaQueryWrapper<PageAsset>()
                        .eq(PageAsset::getAssetKey, key)
                        .eq(PageAsset::getMediaFileId, asset.getMediaFileId()));
                if (exists > 0)
                {
                    throw new PetsBusinessException(PetsErrorCode.INVALID_ARGUMENT,
                            "该图片已配置在目标 key 下");
                }
                asset.setAssetKey(key);
            }
        }
        if (title != null)
        {
            asset.setTitle(truncate(title, MAX_TITLE));
        }
        if (sortOrder != null)
        {
            asset.setSortOrder(sortOrder);
        }
        if (enabled != null)
        {
            asset.setEnabled(enabled);
        }
        if (remark != null)
        {
            asset.setRemark(truncate(remark, MAX_REMARK));
        }
        asset.setUpdatedBy(operatorId);
        asset.setUpdatedAt(LocalDateTime.now());
        pageAssetMapper.updateById(asset);
        return toAdminView(asset);
    }

    /** 删除配置；媒体文件按引用计数决定是否回收。 */
    @Transactional
    public int delete(List<Long> ids)
    {
        if (ids == null || ids.isEmpty())
        {
            throw new PetsBusinessException(PetsErrorCode.INVALID_ARGUMENT, "请选择要删除的配置");
        }
        int removed = 0;
        for (Long id : ids)
        {
            PageAsset asset = pageAssetMapper.selectById(id);
            if (asset == null)
            {
                continue;
            }
            pageAssetMapper.deleteById(id);
            mediaStorageService.releaseIfUnreferenced(asset.getMediaFileId());
            removed++;
        }
        return removed;
    }

    // ------------------------------------------------------------------ 内部

    private PageAsset requireAsset(long id)
    {
        PageAsset asset = pageAssetMapper.selectById(id);
        if (asset == null)
        {
            throw new PetsBusinessException(PetsErrorCode.INVALID_ARGUMENT, "页面配置不存在");
        }
        return asset;
    }

    private List<String> normalizeKeys(List<String> keys)
    {
        if (keys == null || keys.isEmpty())
        {
            return List.of();
        }
        Set<String> normalized = new LinkedHashSet<>();
        for (String key : keys)
        {
            if (key == null || key.isBlank())
            {
                continue;
            }
            normalized.add(requireKey(key));
        }
        if (normalized.size() > MAX_KEYS_PER_QUERY)
        {
            throw new PetsBusinessException(PetsErrorCode.INVALID_ARGUMENT,
                    "单次最多查询 " + MAX_KEYS_PER_QUERY + " 个 key");
        }
        return List.copyOf(normalized);
    }

    private String requireKey(String assetKey)
    {
        String key = assetKey == null ? "" : assetKey.trim().toLowerCase(Locale.ROOT);
        if (!KEY_PATTERN.matcher(key).matches())
        {
            throw new PetsBusinessException(PetsErrorCode.INVALID_ARGUMENT,
                    "key 只能是小写字母、数字或短横线，1-64 个字符");
        }
        return key;
    }

    private long parseFileId(String fileId)
    {
        try
        {
            long value = Long.parseLong(fileId == null ? "" : fileId.trim());
            if (value <= 0)
            {
                throw new NumberFormatException("非正数");
            }
            return value;
        }
        catch (NumberFormatException e)
        {
            throw new PetsBusinessException(PetsErrorCode.INVALID_MEDIA, "图片文件 ID 格式非法");
        }
    }

    private String truncate(String value, int max)
    {
        String normalized = value == null ? "" : value.trim();
        return normalized.length() > max ? normalized.substring(0, max) : normalized;
    }

    private PageAssetImage toImage(PageAsset asset)
    {
        return new PageAssetImage(
                asset.getId() == null ? "" : Long.toString(asset.getId()),
                asset.getMediaFileId() == null ? "" : Long.toString(asset.getMediaFileId()),
                asset.getUrl() == null ? "" : asset.getUrl(),
                asset.getWidth() == null ? 0 : asset.getWidth(),
                asset.getHeight() == null ? 0 : asset.getHeight(),
                asset.getTitle() == null ? "" : asset.getTitle(),
                asset.getSortOrder() == null ? 0 : asset.getSortOrder());
    }

    private AdminPageAsset toAdminView(PageAsset asset)
    {
        return new AdminPageAsset(
                asset.getId() == null ? "" : Long.toString(asset.getId()),
                asset.getAssetKey(),
                asset.getMediaFileId() == null ? "" : Long.toString(asset.getMediaFileId()),
                asset.getUrl() == null ? "" : asset.getUrl(),
                asset.getWidth() == null ? 0 : asset.getWidth(),
                asset.getHeight() == null ? 0 : asset.getHeight(),
                asset.getTitle() == null ? "" : asset.getTitle(),
                asset.getSortOrder() == null ? 0 : asset.getSortOrder(),
                !Boolean.FALSE.equals(asset.getEnabled()),
                asset.getRemark() == null ? "" : asset.getRemark(),
                TimeSupport.toOffsetDateTime(asset.getCreatedAt()),
                TimeSupport.toOffsetDateTime(asset.getUpdatedAt()));
    }
}
