package com.ruoyi.front.mapper;

import com.ruoyi.front.domain.query.FrontUserSecurityState;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * 小程序登录态安全检查。
 */
public interface FrontUserSecurityMapper
{
    /**
     * 实时校验账号状态，并判断当前登录态是否早于最近一次封禁/解封操作。
     *
     * <p>Redis 登录态只保存签发时的账号快照；管理端封禁后必须回到数据库复核，
     * 否则旧 Token 会继续可用。状态操作时间由 `pm_user_status_logs` 记录。</p>
     */
    @Select("""
            SELECT u.status,
                   CASE
                     WHEN u.status <> 0 OR EXISTS (
                       SELECT 1
                         FROM pm_user_status_logs l
                        WHERE l.user_id = u.id
                          AND UNIX_TIMESTAMP(l.created_at) * 1000 >= #{loginTime}
                     ) THEN 1
                     ELSE 0
                   END AS revoked
              FROM pm_user u
             WHERE u.id = #{userId}
            """)
    FrontUserSecurityState selectSecurityState(
            @Param("userId") long userId,
            @Param("loginTime") long loginTime);
}
