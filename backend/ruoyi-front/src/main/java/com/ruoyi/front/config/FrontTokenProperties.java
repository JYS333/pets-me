package com.ruoyi.front.config;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * 小程序 token 配置。
 *
 * @param header 认证请求头
 * @param secret Base64 编码的 HMAC 密钥
 * @param issuer token 签发方
 * @param audience token 使用方
 * @param expireMinutes 登录态有效期（分钟）
 * @param refreshThresholdMinutes 临期自动刷新阈值（分钟）
 */
@Validated
@ConfigurationProperties(prefix = "front.token")
public record FrontTokenProperties(
        @NotBlank String header,
        @NotBlank String secret,
        @NotBlank String issuer,
        @NotBlank String audience,
        @Min(1) long expireMinutes,
        @Min(0) long refreshThresholdMinutes)
{
}
