package com.ruoyi.pets.service.message;

import java.util.Map;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * 默认订阅消息实现：未开启 `wechat.subscribe.enabled` 时直接跳过。
 */
@Component
@ConditionalOnProperty(name = "wechat.subscribe.enabled", havingValue = "false", matchIfMissing = true)
public class NoopSubscribeMessage implements SubscribeMessagePort
{
    @Override
    public boolean send(long userId, String templateKey, String page, Map<String, Object> data)
    {
        return false;
    }
}
