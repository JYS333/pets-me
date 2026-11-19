package com.ruoyi.front.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 用户注册配置。
 *
 * <p>注册入口开关。关闭后所有注册请求都按「不在白名单」拒绝，避免配置误开导致任意手机号注册。</p>
 */
@ConfigurationProperties(prefix = "front.user.register")
public class FrontUserRegistrationProperties
{
    /** 注册入口开关 */
    private boolean enabled = true;

    public boolean isEnabled()
    {
        return enabled;
    }

    public void setEnabled(boolean enabled)
    {
        this.enabled = enabled;
    }
}
