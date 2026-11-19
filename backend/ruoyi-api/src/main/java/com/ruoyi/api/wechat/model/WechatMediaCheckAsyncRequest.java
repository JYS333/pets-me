package com.ruoyi.api.wechat.model;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * 图片异步安全检查请求。
 */
public record WechatMediaCheckAsyncRequest(
        @JsonProperty("media_url") String mediaUrl,
        @JsonProperty("media_type") Integer mediaType,
        @JsonProperty("version") Integer version,
        @JsonProperty("scene") Integer scene,
        @JsonProperty("openid") String openId)
{
}
