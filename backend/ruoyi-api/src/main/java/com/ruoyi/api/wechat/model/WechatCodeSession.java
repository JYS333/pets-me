package com.ruoyi.api.wechat.model;

/**
 * 微信登录 code 换取的最小身份信息。
 *
 * @param appId 小程序 AppID
 * @param openid 同一小程序 AppID 下的用户标识
 * @param unionid 微信开放平台统一标识，可能为空
 */
public record WechatCodeSession(String appId, String openid, String unionid)
{
    @Override
    public String toString()
    {
        return "WechatCodeSession[appId=" + appId + ", openid=***, unionid=***]";
    }
}
