package com.ruoyi.front.domain.wechat;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.JsonNode;

/** 微信图片异步安全检测事件推送。 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record WechatMediaCheckCallback(
        @JsonProperty("ToUserName") String toUserName,
        @JsonProperty("FromUserName") String fromUserName,
        @JsonProperty("CreateTime") Long createTime,
        @JsonProperty("MsgType") String msgType,
        @JsonProperty("Event") String event,
        String appid,
        @JsonProperty("trace_id") String traceId,
        Integer version,
        JsonNode detail,
        Integer errcode,
        String errmsg,
        Result result)
{
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Result(String suggest, Integer label, String prob)
    {
    }
}
