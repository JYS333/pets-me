package com.ruoyi.front;

import com.ruoyi.front.config.FrontDevLoginProperties;
import com.ruoyi.front.config.FrontManualPhoneAuthProperties;
import com.ruoyi.front.config.FrontRateLimitProperties;
import com.ruoyi.front.config.FrontSubscribeProperties;
import com.ruoyi.front.config.FrontTokenProperties;
import com.ruoyi.front.config.FrontUserRegistrationProperties;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.scheduling.annotation.EnableAsync;

/**
 * 小程序前端 API 独立启动入口。
 */
@SpringBootApplication(
        scanBasePackages = { "com.ruoyi.front", "com.ruoyi.pets" },
        exclude = UserDetailsServiceAutoConfiguration.class)
@MapperScan({ "com.ruoyi.front.mapper", "com.ruoyi.pets.mapper" })
@EnableConfigurationProperties({
        FrontTokenProperties.class,
        FrontSubscribeProperties.class,
        FrontRateLimitProperties.class,
        FrontManualPhoneAuthProperties.class,
        FrontUserRegistrationProperties.class,
        FrontDevLoginProperties.class })
@EnableAsync
public class RuoYiFrontApplication
{
    public static void main(String[] args)
    {
        SpringApplication.run(RuoYiFrontApplication.class, args);
    }
}
