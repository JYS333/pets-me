package com.ruoyi.pets.domain.query;

/**
 * 管理端消息列表行（`messages` 左连 `pm_user_profile`）。
 */
public record AdminMessageRow(
        Long id,
        Long userId,
        String userNickname,
        String userPublicNo,
        String messageType,
        String title,
        String body,
        Boolean isRead,
        String targetType,
        Long targetId,
        java.time.LocalDateTime createdAt,
        java.time.LocalDateTime readAt)
{
}
