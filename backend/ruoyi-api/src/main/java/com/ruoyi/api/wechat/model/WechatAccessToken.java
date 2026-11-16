package com.ruoyi.api.wechat.model;

import java.time.Instant;

/**
 * 微信稳定 Access Token 的内部缓存模型。
 *
 * @param value Access Token，不得写入日志
 * @param expiresAt 建议的本地过期时间
 */
public record WechatAccessToken(String value, Instant expiresAt)
{
    @Override
    public String toString()
    {
        return "WechatAccessToken[value=***, expiresAt=" + expiresAt + "]";
    }
}
