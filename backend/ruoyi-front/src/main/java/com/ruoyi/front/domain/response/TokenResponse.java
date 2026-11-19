package com.ruoyi.front.domain.response;

/**
 * Token 获取响应：只返回访问凭证，不返回用户资料和注册状态。
 *
 * @param token 后续请求使用的 Bearer Token
 * @param tokenType 固定为 Bearer
 * @param expiresIn 有效期，单位秒
 * @param expiresAt Token 绝对到期时间，ISO 8601 字符串
 */
public record TokenResponse(String token, String tokenType, long expiresIn, String expiresAt)
{
}
