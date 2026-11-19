package com.ruoyi.api.wechat.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * 微信文本内容安全检查结果。
 *
 * @param errCode 微信错误码
 * @param errMsg  微信错误信息
 * @param result  检查结论
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record WechatSecCheckResponse(
        @JsonProperty("errcode") Integer errCode,
        @JsonProperty("errmsg") String errMsg,
        @JsonProperty("result") Result result)
{
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Result(
            @JsonProperty("suggest") String suggest,
            @JsonProperty("label") Integer label)
    {
    }
}
