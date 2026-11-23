package com.ruoyi.front.domain;

/**
 * 小程序认证域业务错误码。
 *
 * <p>分段规则：1xxx 通用，其中 12xx 归手机号认证。数值以根目录
 * {@code BACKEND_API_CONTRACT_DRAFT.md} 的错误码表为准，禁止在认证域内各写一套字面量。</p>
 */
public final class FrontAuthErrorCode
{
    /** 请求参数错误 */
    public static final int INVALID_ARGUMENT = 1001;
    /** 登录态缺失或已过期 */
    public static final int UNAUTHORIZED = 1002;
    /** 账号已被禁用 */
    public static final int ACCOUNT_DISABLED = 1003;
    /** 操作过于频繁 */
    public static final int RATE_LIMITED = 1004;
    /** 手工填写手机号不在白名单，契约固定为 1203 */
    public static final int MANUAL_PHONE_NOT_ALLOWED = 1203;
    /** 手机号已绑定其他账号 */
    public static final int PHONE_ALREADY_BOUND = 1205;
    /** 联调专用登录入口未开启（默认关闭，仅联调环境开放） */
    public static final int DEV_LOGIN_DISABLED = 1206;

    private FrontAuthErrorCode()
    {
    }
}
