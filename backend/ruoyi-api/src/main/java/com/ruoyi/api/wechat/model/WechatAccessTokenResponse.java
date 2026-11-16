package com.ruoyi.api.wechat.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * 微信稳定 Access Token 响应。
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record WechatAccessTokenResponse(
        @JsonProperty("access_token") String accessToken,
        @JsonProperty("expires_in") Integer expiresIn,
        @JsonProperty("errcode") Integer errCode,
        @JsonProperty("errmsg") String errMsg)
{
    @Override
    public String toString()
    {
        return "WechatAccessTokenResponse[accessToken=***, expiresIn=" + expiresIn
                + ", errCode=" + errCode + "]";
    }
}
