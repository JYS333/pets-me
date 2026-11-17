package com.ruoyi.api.wechat.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * 订阅消息发送结果。
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record WechatSubscribeSendResponse(
        @JsonProperty("errcode") Integer errCode,
        @JsonProperty("errmsg") String errMsg)
{
}
