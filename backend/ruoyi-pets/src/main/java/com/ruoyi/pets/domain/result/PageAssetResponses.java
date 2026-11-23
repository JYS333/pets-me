package com.ruoyi.pets.domain.result;

import java.time.OffsetDateTime;
import java.util.List;

/**
 * 页面配置读模型。
 *
 * <p>`images` 与小程序接口同构：列表按 `sortOrder`、`id` 升序，管理端与小程序共用字段名。
 * 每张图片都带 `jumpType` / `jumpPath`：`none` 不响应点击，`page`/`tab` 走小程序页面，
 * `webview` 走网页容器，`copy` 复制文案。分享卡片信息不在本读模型内，见 `pm_share_config`。</p>
 */
public final class PageAssetResponses
{
    private PageAssetResponses()
    {
    }

    /** 单张配置图片（小程序与管理员共用）。 */
    public record PageAssetImage(
            String id,
            String fileId,
            String url,
            int width,
            int height,
            String title,
            int sortOrder,
            String jumpType,
            String jumpPath)
    {
    }

    /** 按 key 聚合后的图片组（小程序接口）。 */
    public record PageAssetGroup(String key, List<PageAssetImage> images)
    {
    }

    /** 管理端列表行：比小程序多启用状态、备注与维护信息。 */
    public record AdminPageAsset(
            String id,
            String assetKey,
            String fileId,
            String url,
            int width,
            int height,
            String title,
            int sortOrder,
            boolean enabled,
            String jumpType,
            String jumpPath,
            String remark,
            OffsetDateTime createdAt,
            OffsetDateTime updatedAt)
    {
    }

    /** 配置键使用概览：管理端下拉与统计用。 */
    public record PageAssetKeySummary(String key, long total, long enabledCount)
    {
    }
}
