package com.ruoyi.api.wechat.model;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * 文本内容安全检查请求。
 */
public record WechatSecCheckRequest(
        @JsonProperty("content") String content,
        @JsonProperty("version") Integer version,
        @JsonProperty("scene") Integer scene,
        @JsonProperty("openid") String openId)
{
}
