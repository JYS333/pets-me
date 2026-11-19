package com.ruoyi.front.config;

import java.util.HashMap;
import java.util.Map;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 小接口限流配置：按动作配置窗口秒数与窗口内最大次数。
 */
@ConfigurationProperties(prefix = "front.rate-limit")
public class FrontRateLimitProperties
{
    /** 总开关，测试环境可关闭 */
    private boolean enabled = true;
    /** 动作 -> 窗口内最大请求次数 */
    private Map<String, Integer> limits = new HashMap<>(Map.of(
            "login", 10,
            "post-create", 10,
            "vote-create", 10,
            "media-upload", 30,
            "phone-manual", 5,
            "register", 5));
    /** 窗口长度（秒） */
    private long windowSeconds = 60;

    public boolean isEnabled()
    {
        return enabled;
    }

    public void setEnabled(boolean enabled)
    {
        this.enabled = enabled;
    }

    public Map<String, Integer> getLimits()
    {
        return limits;
    }

    public void setLimits(Map<String, Integer> limits)
    {
        this.limits = limits == null ? new HashMap<>() : limits;
    }

    public long getWindowSeconds()
    {
        return windowSeconds;
    }

    public void setWindowSeconds(long windowSeconds)
    {
        this.windowSeconds = windowSeconds;
    }
}
