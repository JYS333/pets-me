package com.ruoyi.api.wechat.model;

/**
 * 微信手机号授权 code 请求。
 *
 * @param code getPhoneNumber 返回的一次性 code
 */
public record WechatPhoneRequest(String code)
{
    @Override
    public String toString()
    {
        return "WechatPhoneRequest[code=***]";
    }
}
