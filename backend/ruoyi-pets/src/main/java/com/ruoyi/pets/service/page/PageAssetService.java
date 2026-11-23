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
 * <p>一个 key 可以配置一张或多张图片（首页 Banner、运营图片位）。图片地址、宽高一律取
 * `media_files` 的上传解析结果，不接受客户端传入；删除配置时按引用计数回收媒体文件。</p>
 *
 * <p>Banner 位需要点击行为：每张图片带 `jumpType`（`none|page|tab|webview|copy`）与 `jumpPath`。
 * 服务端按类型校验路径形态，避免运营填出端上打不开的地址。</p>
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
    private static final int MAX_JUMP_PATH = 512;

    /** 跳转方式：不跳转 / 小程序页面 / tabBar 页面 / 网页 / 复制文本。 */
    public static final String JUMP_NONE = "none";
    public static final String JUMP_PAGE = "page";
    public static final String JUMP_TAB = "tab";
    public static final String JUMP_WEBVIEW = "webview";
    public static final String JUMP_COPY = "copy";

    private static final Set<String> JUMP_TYPES = Set.of(
            JUMP_NONE, JUMP_PAGE, JUMP_TAB, JUMP_WEBVIEW, JUMP_COPY);
    private static final List<String> JUMP_TYPE_HINTS = List.of(
            "none（不跳转）", "page（小程序页面）", "tab（tabBar 页面）",
            "webview（网页）", "copy（复制文本）");
    /** 页面路径里出现这些片段一律拒绝，避免把协议或脚本当路径存下来。 */
    private static final Pattern JUMP_PATH_WHITESPACE = Pattern.compile("\\s");
    private static final Pattern WEB_URL = Pattern.compile("^(?i:https?)://[^\\s/$.?#].[^\\s]*$");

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
            String jumpType,
            String jumpPath,
            String remark)
    {
        String key = requireKey(assetKey);
        long mediaFileId = parseFileId(fileId);
        JumpConfig jump = normalizeJump(jumpType, jumpPath, JUMP_NONE, "");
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
        asset.setJumpType(jump.type());
        asset.setJumpPath(jump.path());
        asset.setRemark(truncate(remark, MAX_REMARK));
        asset.setCreatedBy(operatorId);
        asset.setUpdatedBy(operatorId);
        asset.setCreatedAt(now);
        asset.setUpdatedAt(now);
        pageAssetMapper.insert(asset);
        return toAdminView(asset);
    }

    /**
     * 修改配置：只允许改 key、排序、标题、启用状态、跳转与备注，图片本身通过删除后重新上传更换。
     *
     * <p>`jumpType` 与 `jumpPath` 未传时保持原值；只改方式（例如 page→none）会把路径一并清空。</p>
     */
    @Transactional
    public AdminPageAsset update(
            long operatorId,
            long id,
            String assetKey,
            String title,
            Integer sortOrder,
            Boolean enabled,
            String jumpType,
            String jumpPath,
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
        if (jumpType != null || jumpPath != null)
        {
            JumpConfig jump = normalizeJump(
                    jumpType,
                    jumpPath,
                    asset.getJumpType() == null ? JUMP_NONE : asset.getJumpType(),
                    asset.getJumpPath() == null ? "" : asset.getJumpPath());
            asset.setJumpType(jump.type());
            asset.setJumpPath(jump.path());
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

    /**
     * 归一化并校验一组跳转配置。
     *
     * <p>`jumpType` 为空时沿用 `fallbackType`；`jumpPath` 为空时沿用 `fallbackPath`。
     * 目标为 `none` 时路径一律清空，避免停用跳转后仍残留旧地址。</p>
     */
    private JumpConfig normalizeJump(
            String jumpType,
            String jumpPath,
            String fallbackType,
            String fallbackPath)
    {
        String type = jumpType == null || jumpType.isBlank()
                ? fallbackType
                : jumpType.trim().toLowerCase(Locale.ROOT);
        if (!JUMP_TYPES.contains(type))
        {
            throw new PetsBusinessException(PetsErrorCode.INVALID_ARGUMENT,
                    "跳转方式只能是 " + String.join("、", JUMP_TYPE_HINTS));
        }
        String rawPath = jumpPath == null ? fallbackPath : jumpPath.trim();
        if (JUMP_NONE.equals(type))
        {
            return new JumpConfig(JUMP_NONE, "");
        }
        if (rawPath.isEmpty())
        {
            throw new PetsBusinessException(PetsErrorCode.INVALID_ARGUMENT,
                    "跳转方式为 " + type + " 时，跳转路径不能为空");
        }
        if (rawPath.length() > MAX_JUMP_PATH)
        {
            throw new PetsBusinessException(PetsErrorCode.INVALID_ARGUMENT,
                    "跳转路径不能超过 " + MAX_JUMP_PATH + " 个字符");
        }
        switch (type)
        {
            case JUMP_PAGE, JUMP_TAB -> requireInternalPath(rawPath, type);
            case JUMP_WEBVIEW -> requireWebUrl(rawPath);
            default -> requireCopyText(rawPath);
        }
        return new JumpConfig(type, rawPath);
    }

    private void requireInternalPath(String path, String type)
    {
        if (!path.startsWith("/") || path.startsWith("//"))
        {
            throw new PetsBusinessException(PetsErrorCode.INVALID_ARGUMENT,
                    "小程序页面路径必须以单个 / 开头，例如 /pages/community/index");
        }
        if (JUMP_PATH_WHITESPACE.matcher(path).find())
        {
            throw new PetsBusinessException(PetsErrorCode.INVALID_ARGUMENT, "小程序页面路径不能包含空白字符");
        }
        if (path.contains("://"))
        {
            throw new PetsBusinessException(PetsErrorCode.INVALID_ARGUMENT,
                    "网页地址请把跳转方式改为 webview");
        }
        if (JUMP_TAB.equals(type) && path.contains("?"))
        {
            // wx.switchTab 不接受 query，带了会被端上静默丢弃。
            throw new PetsBusinessException(PetsErrorCode.INVALID_ARGUMENT,
                    "tabBar 页面不支持带参数，请改用 page 方式");
        }
    }

    private void requireWebUrl(String path)
    {
        if (!WEB_URL.matcher(path).matches())
        {
            throw new PetsBusinessException(PetsErrorCode.INVALID_ARGUMENT,
                    "网页跳转路径必须是以 http:// 或 https:// 开头的完整地址");
        }
    }

    private void requireCopyText(String path)
    {
        if (path.isBlank())
        {
            throw new PetsBusinessException(PetsErrorCode.INVALID_ARGUMENT, "复制内容不能为空");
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
                asset.getSortOrder() == null ? 0 : asset.getSortOrder(),
                asset.getJumpType() == null ? JUMP_NONE : asset.getJumpType(),
                asset.getJumpPath() == null ? "" : asset.getJumpPath());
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
                asset.getJumpType() == null ? JUMP_NONE : asset.getJumpType(),
                asset.getJumpPath() == null ? "" : asset.getJumpPath(),
                asset.getRemark() == null ? "" : asset.getRemark(),
                TimeSupport.toOffsetDateTime(asset.getCreatedAt()),
                TimeSupport.toOffsetDateTime(asset.getUpdatedAt()));
    }

    /** 跳转方式与目标的归一化结果。 */
    private record JumpConfig(String type, String path)
    {
    }
}
