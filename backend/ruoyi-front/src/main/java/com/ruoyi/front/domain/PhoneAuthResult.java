package com.ruoyi.front.domain;

import java.util.Locale;

/**
 * 手机号认证结果，写入 {@code pm_phone_auth_logs.result}。
 */
public enum PhoneAuthResult
{
    /** 认证成功并已绑定手机号 */
    SUCCESS,
    /** 手机号不在白名单 */
    NOT_WHITELISTED,
    /** 手工认证入口已关闭 */
    MANUAL_DISABLED,
    /** 手机号格式不合法 */
    INVALID_FORMAT,
    /** 账号已被禁用 */
    ACCOUNT_DISABLED,
    /** 手机号已绑定其他账号 */
    PHONE_TAKEN,
    /** 内部异常（加密、写库等） */
    ERROR;

    /** 落库与日志使用的稳定小写标识。 */
    public String value()
    {
        return name().toLowerCase(Locale.ROOT);
    }
}
