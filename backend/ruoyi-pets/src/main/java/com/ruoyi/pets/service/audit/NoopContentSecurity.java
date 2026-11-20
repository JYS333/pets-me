package com.ruoyi.pets.service.audit;

import java.util.List;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * 默认内容安全实现：未开启 `wechat.content-security.enabled` 时一律放行。
 */
@Component
@ConditionalOnProperty(name = "wechat.content-security.enabled", havingValue = "false", matchIfMissing = true)
public class NoopContentSecurity implements ContentSecurityPort
{
    @Override
    public Result checkText(long userId, String content)
    {
        return Result.pass();
    }

    @Override
    public List<ImageCheckResult> submitImages(long userId, List<ImageAsset> images)
    {
        return List.of();
    }
}
