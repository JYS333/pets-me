package com.ruoyi.api.wechat.config;

import com.dtflys.forest.springboot.annotation.ForestScan;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ruoyi.api.wechat.WechatMiniProgramApi;
import com.ruoyi.api.wechat.client.WechatMiniProgramForestClient;
import com.ruoyi.api.wechat.service.ForestWechatMiniProgramApi;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.data.redis.core.StringRedisTemplate;

/**
 * 微信小程序外部接口自动装配。
 */
@AutoConfiguration
@ForestScan(basePackages = "com.ruoyi.api.wechat.client")
@EnableConfigurationProperties(WechatMiniProgramProperties.class)
@ConditionalOnProperty(prefix = "wechat.miniprogram", name = "enabled",
        havingValue = "true", matchIfMissing = true)
public class WechatMiniProgramApiAutoConfiguration
{
    @Bean
    @ConditionalOnMissingBean
    public WechatMiniProgramApi wechatMiniProgramApi(
            WechatMiniProgramForestClient client,
            WechatMiniProgramProperties properties,
            StringRedisTemplate redisTemplate,
            ObjectMapper objectMapper)
    {
        return new ForestWechatMiniProgramApi(client, properties, redisTemplate, objectMapper);
    }
}
