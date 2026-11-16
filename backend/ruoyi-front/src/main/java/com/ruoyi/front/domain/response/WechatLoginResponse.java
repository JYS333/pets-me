package com.ruoyi.front.domain.response;

/**
 * 小程序登录响应，仅包含客户端认证所需字段。
 *
 * @param token 小程序 API token
 * @param tokenType token 类型，固定为 Bearer
 * @param expiresIn 绝对有效期，单位秒
 * @param phoneBound 当前用户是否已完成手机号授权
 */
public record WechatLoginResponse(String token, String tokenType, long expiresIn, boolean phoneBound)
{
    @Override
    public String toString()
    {
        return "WechatLoginResponse[token=***, tokenType=" + tokenType
                + ", expiresIn=" + expiresIn + ", phoneBound=" + phoneBound + "]";
    }
}
