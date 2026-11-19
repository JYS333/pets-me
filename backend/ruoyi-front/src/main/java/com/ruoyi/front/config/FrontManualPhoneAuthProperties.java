package com.ruoyi.front.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 白名单手机号手工认证配置。
 *
 * <p>当前阶段小程序唯一的手机号验证入口是白名单手工认证，白名单只允许来自环境变量或
 * 配置中心，禁止写进代码、接口响应或小程序包。白名单为空表示拒绝任何手工认证，
 * 这是安全默认值：运维漏配时表现为「手机号不在白名单内」，而不是「人人可注册」。</p>
 */
@ConfigurationProperties(prefix = "front.phone.manual-auth")
public class FrontManualPhoneAuthProperties
{
    /** 手工认证入口开关；关闭后所有手工认证请求都按「不在白名单」拒绝 */
    private boolean enabled = true;
    /** 白名单手机号，多个用逗号、分号或空白分隔；非法项忽略 */
    private String whitelist = "";

    public boolean isEnabled()
    {
        return enabled;
    }

    public void setEnabled(boolean enabled)
    {
        this.enabled = enabled;
    }

    public String getWhitelist()
    {
        return whitelist;
    }

    public void setWhitelist(String whitelist)
    {
        this.whitelist = whitelist == null ? "" : whitelist;
    }
}
