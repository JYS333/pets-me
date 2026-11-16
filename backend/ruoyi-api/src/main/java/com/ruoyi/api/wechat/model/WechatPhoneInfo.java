package com.ruoyi.api.wechat.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * 微信手机号授权返回信息。
 *
 * <p>该对象只在外部适配层到业务层之间短暂传递，落库前必须加密。</p>
 *
 * @param phoneNumber 带国家码的手机号
 * @param purePhoneNumber 不带国家码的手机号
 * @param countryCode 国家码
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record WechatPhoneInfo(String phoneNumber, String purePhoneNumber, String countryCode)
{
    @Override
    public String toString()
    {
        return "WechatPhoneInfo[phoneNumber=***, purePhoneNumber=***, countryCode=" + countryCode + "]";
    }
}
