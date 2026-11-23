package com.ruoyi.pets.domain.result;

import java.time.OffsetDateTime;

/**
 * 协议规范读模型（契约 §5.41）。
 *
 * <p>小程序列表只给入口信息，详情单独取，避免设置页一次拉全量正文。</p>
 */
public final class PolicyResponses
{
    private PolicyResponses()
    {
    }

    /** 列表项：只返回已启用协议，按 sortOrder、keyword 升序。 */
    public record PolicySummary(
            String keyword,
            String title,
            int sortOrder,
            OffsetDateTime updatedAt)
    {
    }

    /** 详情：content 为已过滤的 HTML，可直接交给小程序 rich-text。 */
    public record PolicyDetail(
            String keyword,
            String title,
            String content,
            OffsetDateTime updatedAt)
    {
    }

    /** 管理端列表行：比小程序多启用状态、备注与维护信息。 */
    public record AdminPolicy(
            String id,
            String keyword,
            String title,
            String content,
            boolean enabled,
            int sortOrder,
            String remark,
            OffsetDateTime createdAt,
            OffsetDateTime updatedAt)
    {
    }
}
