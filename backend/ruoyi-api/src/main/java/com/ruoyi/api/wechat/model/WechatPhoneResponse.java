package com.ruoyi.api.wechat.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * 微信手机号授权响应。
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record WechatPhoneResponse(
        @JsonProperty("errcode") Integer errCode,
        @JsonProperty("errmsg") String errMsg,
        @JsonProperty("phone_info") WechatPhoneInfo phoneInfo)
{
}
