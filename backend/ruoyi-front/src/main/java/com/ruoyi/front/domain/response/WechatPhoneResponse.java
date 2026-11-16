package com.ruoyi.front.domain.response;

/**
 * 手机号授权响应，不包含手机号明文。
 *
 * @param phoneBound 是否授权成功
 * @param phoneMasked 脱敏手机号
 * @param authorizedAt 授权时间
 */
public record WechatPhoneResponse(boolean phoneBound, String phoneMasked, String authorizedAt)
{
}
