package com.ruoyi.front.security;

import java.time.Instant;

/**
 * 新签发的小程序 token。
 *
 * @param value 原始 token，只返回客户端，不得写入日志
 * @param expiresAt 绝对过期时间
 */
public record MiniProgramToken(String value, Instant expiresAt)
{
    @Override
    public String toString()
    {
        return "MiniProgramToken[value=***, expiresAt=" + expiresAt + "]";
    }
}
