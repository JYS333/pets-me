package com.ruoyi.pets.domain.result;

/**
 * 管理端用户封禁/解封操作记录。
 *
 * @param id 日志 ID
 * @param userId 被操作用户 ID
 * @param beforeStatus 操作前：active/disabled
 * @param afterStatus 操作后：active/disabled
 * @param reason 操作原因
 * @param operatorId 管理端操作人 ID
 * @param operatorName 管理端操作人登录名
 * @param createdAt 操作时间
 */
public record UserStatusLogView(
        String id,
        String userId,
        String beforeStatus,
        String afterStatus,
        String reason,
        String operatorId,
        String operatorName,
        String createdAt)
{
}
