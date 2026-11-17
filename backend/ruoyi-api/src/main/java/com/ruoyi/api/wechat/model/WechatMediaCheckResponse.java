package com.ruoyi.api.wechat.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * 微信图片异步安全检查结果，只返回 traceId，结论由回调或查询获取。
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record WechatMediaCheckResponse(
        @JsonProperty("errcode") Integer errCode,
        @JsonProperty("errmsg") String errMsg,
        @JsonProperty("trace_id") String traceId)
{
}
