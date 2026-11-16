package com.ruoyi.front.config;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * 手机号加密配置。
 *
 * @param aesKey Base64 编码的 AES-256 密钥
 * @param hmacKey Base64 编码的 HMAC-SHA256 密钥
 */
@Validated
@ConfigurationProperties(prefix = "front.phone.crypto")
public record PhoneCryptoProperties(@NotBlank String aesKey, @NotBlank String hmacKey)
{
}
