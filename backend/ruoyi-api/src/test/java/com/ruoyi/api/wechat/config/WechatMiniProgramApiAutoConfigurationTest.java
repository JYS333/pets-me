package com.ruoyi.api.wechat.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import com.dtflys.forest.springboot.ForestAutoConfiguration;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ruoyi.api.wechat.WechatMiniProgramApi;
import com.ruoyi.api.wechat.client.WechatMiniProgramForestClient;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.autoconfigure.AutoConfigurationPackages;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.support.GenericApplicationContext;
import org.springframework.data.redis.core.StringRedisTemplate;

class WechatMiniProgramApiAutoConfigurationTest
{
    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(
                    ForestAutoConfiguration.class,
                    WechatMiniProgramApiAutoConfiguration.class))
            .withBean(StringRedisTemplate.class, () -> mock(StringRedisTemplate.class))
            .withBean(ObjectMapper.class, ObjectMapper::new)
            .withInitializer(context -> AutoConfigurationPackages.register(
                    (GenericApplicationContext) context, "com.ruoyi.api.wechat.client"))
            .withPropertyValues(
                    "wechat.miniprogram.base-url=https://api.weixin.qq.com",
                    "wechat.miniprogram.app-id=test-app-id",
                    "wechat.miniprogram.app-secret=test-app-secret",
                    "wechat.miniprogram.connect-timeout=3s",
                    "wechat.miniprogram.read-timeout=5s",
                    "wechat.miniprogram.access-token-safety-seconds=300");

    @Test
    void shouldCreateForestClientAndFacade()
    {
        contextRunner.run(context -> {
            assertThat(context).hasSingleBean(WechatMiniProgramForestClient.class);
            assertThat(context).hasSingleBean(WechatMiniProgramApi.class);
        });
    }
}
