package com.ruoyi.api.wechat.model;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * 微信稳定 Access Token 请求。
 *
 * @param grantType 固定 client_credential
 * @param appId 小程序 AppID
 * @param appSecret 小程序 AppSecret
 * @param forceRefresh 是否强制刷新
 */
public record WechatStableTokenRequest(
        @JsonProperty("grant_type") String grantType,
        @JsonProperty("appid") String appId,
        @JsonProperty("secret") String appSecret,
        @JsonProperty("force_refresh") boolean forceRefresh)
{
    @Override
    public String toString()
    {
        return "WechatStableTokenRequest[grantType=" + grantType + ", appId=" + appId
                + ", appSecret=***, forceRefresh=" + forceRefresh + "]";
    }
}
