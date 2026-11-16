package com.ruoyi.api.wechat.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * 微信 jscode2session 原始响应。
 *
 * <p>session_key 被显式忽略，不进入业务层。</p>
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record WechatSessionResponse(
        @JsonProperty("openid") String openId,
        @JsonProperty("unionid") String unionId,
        @JsonProperty("errcode") Integer errCode,
        @JsonProperty("errmsg") String errMsg)
{
}
