package com.ruoyi.front.config;

import java.util.HashMap;
import java.util.Map;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 微信订阅消息配置：开关 + 模板键到模板 ID 的映射。
 */
@ConfigurationProperties(prefix = "wechat.subscribe")
public class FrontSubscribeProperties
{
    /** 是否启用订阅消息发送 */
    private boolean enabled = false;
    /** 模板键（care-reminder / vote-closed / audit-result）到模板 ID */
    private Map<String, String> templates = new HashMap<>();

    public boolean isEnabled()
    {
        return enabled;
    }

    public void setEnabled(boolean enabled)
    {
        this.enabled = enabled;
    }

    public Map<String, String> getTemplates()
    {
        return templates;
    }

    public void setTemplates(Map<String, String> templates)
    {
        this.templates = templates == null ? new HashMap<>() : templates;
    }
}
