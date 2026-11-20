package com.ruoyi.pets.domain.result;

import java.time.OffsetDateTime;

/**
 * 管理端站内信（消息）读模型。
 *
 * <p>消息由业务事件写入，管理端只做查看、统计与人工补发系统消息，不提供逐条编辑。</p>
 */
public final class MessageAdminResponses
{
    private MessageAdminResponses()
    {
    }

    /** 消息列表行：带上收件人昵称与公开用户号，便于管理端直接辨认。 */
    public record AdminMessage(
            String id,
            String userId,
            String userNickname,
            String userPublicNo,
            String type,
            String title,
            String body,
            boolean isRead,
            String targetType,
            String targetId,
            OffsetDateTime createdAt,
            OffsetDateTime readAt)
    {
    }

    /** 顶部统计：总量、未读与三类消息数。 */
    public record MessageStats(
            long total,
            long unread,
            long interaction,
            long service,
            long system)
    {
    }
}
