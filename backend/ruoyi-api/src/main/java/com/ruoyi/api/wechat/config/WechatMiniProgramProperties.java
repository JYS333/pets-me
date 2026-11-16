package com.ruoyi.api.wechat.config;

import java.time.Duration;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * 微信小程序开放接口配置。
 *
 * @param baseUrl 微信 API 地址
 * @param appId 小程序 AppID
 * @param appSecret 小程序 AppSecret
 * @param connectTimeout 连接超时
 * @param readTimeout 读取超时
 * @param accessTokenSafetySeconds Access Token 提前刷新秒数
 */
@Validated
@ConfigurationProperties(prefix = "wechat.miniprogram")
public record WechatMiniProgramProperties(
        @NotBlank String baseUrl,
        @NotBlank String appId,
        @NotBlank String appSecret,
        @NotNull Duration connectTimeout,
        @NotNull Duration readTimeout,
        int accessTokenSafetySeconds)
{
}
