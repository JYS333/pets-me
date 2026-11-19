package com.ruoyi.pets.service.profile;

/**
 * 用户认证域信息端口。
 *
 * <p>手机号绑定状态和账号状态属于认证域（`pm_user`、`pm_user_phone`），领域层不直接依赖它们；
 * 由 `ruoyi-front` 提供实现，管理端等其它进程未提供实现时按「未绑定手机号 + 正常账号」兜底。</p>
 */
public interface UserAccountPort
{
    /**
     * 认证域账号信息。
     *
     * @param phoneBound 是否已有已验证手机号
     * @param phoneMasked 脱敏手机号，未绑定时为空串
     * @param accountStatus 账号状态：`active` 或 `disabled`
     */
    record AccountInfo(boolean phoneBound, String phoneMasked, String accountStatus)
    {
        /** 兜底值：未绑定手机号、账号正常。 */
        public static AccountInfo unboundActive()
        {
            return new AccountInfo(false, "", "active");
        }
    }

    /**
     * 查询指定用户的认证域账号信息。
     *
     * @param userId 用户 ID
     * @return 账号信息，查不到时返回兜底值
     */
    AccountInfo describe(long userId);
}
