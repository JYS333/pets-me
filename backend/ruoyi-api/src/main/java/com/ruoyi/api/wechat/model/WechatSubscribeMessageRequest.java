package com.ruoyi.api.wechat.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.Map;

/**
 * 订阅消息发送请求。
 */
public record WechatSubscribeMessageRequest(
        @JsonProperty("touser") String toUser,
        @JsonProperty("template_id") String templateId,
        @JsonProperty("page") String page,
        @JsonProperty("miniprogram_state") String miniProgramState,
        @JsonProperty("lang") String lang,
        @JsonProperty("data") Map<String, Object> data)
{
}
