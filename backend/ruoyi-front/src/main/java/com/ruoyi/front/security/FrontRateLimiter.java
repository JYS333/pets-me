package com.ruoyi.front.security;

import com.ruoyi.front.config.FrontRateLimitProperties;
import com.ruoyi.pets.domain.PetsErrorCode;
import com.ruoyi.pets.exception.PetsBusinessException;
import java.time.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

/**
 * 基于 Redis 的固定窗口限流：登录、发帖、投票、上传等动作按用户或 IP 计数。
 *
 * <p>窗口到期自动过期；Redis 异常时放行并记录告警，避免限流本身成为故障点。</p>
 */
@Component
public class FrontRateLimiter
{
    private static final Logger LOG = LoggerFactory.getLogger(FrontRateLimiter.class);
    private static final String KEY_PREFIX = "ruoyi:front:rate:";

    private final StringRedisTemplate redisTemplate;
    private final FrontRateLimitProperties properties;

    public FrontRateLimiter(StringRedisTemplate redisTemplate, FrontRateLimitProperties properties)
    {
        this.redisTemplate = redisTemplate;
        this.properties = properties;
    }

    /**
     * 按用户限流。
     *
     * @param action 动作键，见配置 front.rate-limit.limits
     * @param userId 用户 ID；为空时退化为不限流
     */
    public void checkUser(String action, Long userId)
    {
        if (userId == null)
        {
            return;
        }
        acquire(action, "u:" + userId);
    }

    /** 按 IP 限流，用于登录等未登录接口。 */
    public void checkIp(String action, String ip)
    {
        acquire(action, "ip:" + (ip == null || ip.isBlank() ? "unknown" : ip));
    }

    private void acquire(String action, String identity)
    {
        if (!properties.isEnabled())
        {
            return;
        }
        Integer limit = properties.getLimits().get(action);
        if (limit == null || limit <= 0)
        {
            return;
        }
        String key = KEY_PREFIX + action + ":" + identity;
        try
        {
            Long current = redisTemplate.opsForValue().increment(key);
            if (current != null && current == 1L)
            {
                redisTemplate.expire(key, Duration.ofSeconds(properties.getWindowSeconds()));
            }
            if (current != null && current > limit)
            {
                throw new PetsBusinessException(PetsErrorCode.RATE_LIMITED, "操作过于频繁，请稍后再试");
            }
        }
        catch (PetsBusinessException e)
        {
            throw e;
        }
        catch (RuntimeException e)
        {
            LOG.warn("限流计数失败，按放行处理：action={}", action, e);
        }
    }
}
