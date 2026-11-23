package com.ruoyi.front.domain.response;

/**
 * 联调专用登录响应：与 {@link TokenResponse} 同形的访问凭证，附加定位用的小程序身份字段。
 *
 * <p>该响应只出现在 {@code POST /api/v1/auth/dev/login}（默认关闭的联调入口），
 * 正式登录链路仍不得返回 openid/unionid。</p>
 *
 * @param token 后续请求使用的 Bearer Token
 * @param tokenType 固定为 Bearer
 * @param expiresIn 有效期，单位秒
 * @param expiresAt Token 绝对到期时间，ISO 8601 字符串
 * @param userId 小程序用户 ID
 * @param appId 账号归属的小程序 AppID
 * @param openid 小程序 openid
 * @param unionid 微信开放平台 unionid，未提供时为空串
 * @param created 本次调用是否新建了账号
 */
public record DevLoginResponse(
        String token,
        String tokenType,
        long expiresIn,
        String expiresAt,
        String userId,
        String appId,
        String openid,
        String unionid,
        boolean created)
{
}
