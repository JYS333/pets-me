package com.ruoyi.api.wechat.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ruoyi.api.wechat.WechatMiniProgramApi;
import com.ruoyi.api.wechat.client.WechatMiniProgramForestClient;
import com.ruoyi.api.wechat.config.WechatMiniProgramProperties;
import com.ruoyi.api.wechat.exception.WechatApiException;
import com.ruoyi.api.wechat.model.WechatAccessToken;
import com.ruoyi.api.wechat.model.WechatAccessTokenResponse;
import com.ruoyi.api.wechat.model.WechatCodeSession;
import com.ruoyi.api.wechat.model.WechatPhoneInfo;
import com.ruoyi.api.wechat.model.WechatPhoneRequest;
import com.ruoyi.api.wechat.model.WechatPhoneResponse;
import com.ruoyi.api.wechat.model.WechatSessionResponse;
import com.ruoyi.api.wechat.model.WechatMediaCheckAsyncRequest;
import com.ruoyi.api.wechat.model.WechatMediaCheckResponse;
import com.ruoyi.api.wechat.model.WechatSecCheckRequest;
import com.ruoyi.api.wechat.model.WechatSecCheckResponse;
import com.ruoyi.api.wechat.model.WechatStableTokenRequest;
import com.ruoyi.api.wechat.model.WechatSubscribeMessageRequest;
import com.ruoyi.api.wechat.model.WechatSubscribeSendResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.Collections;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;

/**
 * 基于 Forest 的微信小程序接口实现。
 *
 * <p>登录 code 和手机号 code 均为一次性凭据，不做自动重试；仅 Access Token
 * 获取和失效恢复允许有限重试。</p>
 */
public class ForestWechatMiniProgramApi implements WechatMiniProgramApi
{
    private static final Logger LOG = LoggerFactory.getLogger(ForestWechatMiniProgramApi.class);
    private static final String ACCESS_TOKEN_KEY_PREFIX = "ruoyi:wechat:access-token:";
    private static final String ACCESS_TOKEN_LOCK_PREFIX = "ruoyi:wechat:access-token-lock:";
    private static final String ACCESS_TOKEN_INVALID_CODES = "40001,40014,42001";
    private static final DefaultRedisScript<Long> UNLOCK_SCRIPT = new DefaultRedisScript<>(
            "if redis.call('get', KEYS[1]) == ARGV[1] then "
                    + "return redis.call('del', KEYS[1]) else return 0 end",
            Long.class);

    private final WechatMiniProgramForestClient client;
    private final WechatMiniProgramProperties properties;
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    public ForestWechatMiniProgramApi(
            WechatMiniProgramForestClient client,
            WechatMiniProgramProperties properties,
            StringRedisTemplate redisTemplate,
            ObjectMapper objectMapper)
    {
        this.client = client;
        this.properties = properties;
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
    }

    @Override
    public WechatCodeSession codeToSession(String code)
    {
        try
        {
            WechatSessionResponse response = client.codeToSession(
                    properties.appId(), properties.appSecret(), code, "authorization_code");
            if (response == null || response.errCode() != null)
            {
                LOG.warn("微信登录 code 校验失败, errCode={}, errMsg={}",
                        response == null ? null : response.errCode(),
                        response == null ? null : response.errMsg());
                throw new WechatApiException(1101, "登录凭证已失效，请重试");
            }
            if (response.openId() == null || response.openId().isBlank())
            {
                throw new WechatApiException(1102, "微信登录服务返回异常");
            }
            return new WechatCodeSession(properties.appId(), response.openId(), response.unionId());
        }
        catch (WechatApiException e)
        {
            throw e;
        }
        catch (Exception e)
        {
            LOG.error("调用微信 jscode2session 失败", e);
            throw new WechatApiException(1102, "微信登录服务暂不可用", e);
        }
    }

    @Override
    public WechatPhoneInfo getPhoneNumber(String code)
    {
        WechatAccessToken accessToken = getAccessToken(false);
        WechatPhoneResponse response = callPhoneNumber(code, accessToken.value());
        if (response != null && isInvalidToken(response.errCode()))
        {
            evictAccessToken();
            accessToken = getAccessToken(true);
            response = callPhoneNumber(code, accessToken.value());
        }
        if (response == null || response.errCode() != null || response.phoneInfo() == null)
        {
            LOG.warn("微信手机号授权失败, errCode={}, errMsg={}",
                    response == null ? null : response.errCode(),
                    response == null ? null : response.errMsg());
            throw new WechatApiException(1201, "手机号授权凭证已失效，请重试");
        }
        WechatPhoneInfo phoneInfo = response.phoneInfo();
        if (isBlank(phoneInfo.purePhoneNumber()) && isBlank(phoneInfo.phoneNumber()))
        {
            throw new WechatApiException(1202, "微信手机号服务返回异常");
        }
        return phoneInfo;
    }

    @Override
    public String secCheck(String openId, String content, int scene)
    {
        WechatSecCheckResponse response = callWithToken(
                accessToken -> client.msgSecCheck(accessToken,
                        new WechatSecCheckRequest(content, 2, scene, openId)));
        if (response == null || response.result() == null || isBlank(response.result().suggest()))
        {
            LOG.warn("微信文本安全检查返回异常, errCode={}", response == null ? null : response.errCode());
            throw new WechatApiException(1301, "内容安全检查暂不可用");
        }
        return response.result().suggest();
    }

    @Override
    public String mediaCheckAsync(String openId, String mediaUrl, int mediaType)
    {
        WechatMediaCheckResponse response = callWithToken(
                accessToken -> client.mediaCheckAsync(accessToken,
                        new WechatMediaCheckAsyncRequest(mediaUrl, mediaType, 2, 2, openId)));
        if (response == null || isBlank(response.traceId()))
        {
            LOG.warn("微信图片安全检查返回异常, errCode={}", response == null ? null : response.errCode());
            throw new WechatApiException(1302, "图片安全检查暂不可用");
        }
        return response.traceId();
    }

    @Override
    public boolean sendSubscribeMessage(
            String openId, String templateId, String page, java.util.Map<String, Object> data)
    {
        if (isBlank(openId) || isBlank(templateId))
        {
            return false;
        }
        try
        {
            WechatSubscribeSendResponse response = callWithToken(
                    accessToken -> client.sendSubscribeMessage(accessToken,
                            new WechatSubscribeMessageRequest(openId, templateId, page, "formal", "zh_CN", data)));
            if (response != null && (response.errCode() == null || response.errCode() == 0))
            {
                return true;
            }
            LOG.warn("订阅消息发送失败, errCode={}, errMsg={}",
                    response == null ? null : response.errCode(),
                    response == null ? null : response.errMsg());
            return false;
        }
        catch (RuntimeException e)
        {
            LOG.warn("订阅消息发送异常，已忽略", e);
            return false;
        }
    }

    /**
     * 带 Access Token 的调用，遇到 token 失效时刷新并重试一次。
     */
    private <T> T callWithToken(java.util.function.Function<String, T> invoker)
    {
        WechatAccessToken accessToken = getAccessToken(false);
        try
        {
            return invoker.apply(accessToken.value());
        }
        catch (Exception first)
        {
            evictAccessToken();
            WechatAccessToken refreshed = getAccessToken(true);
            return invoker.apply(refreshed.value());
        }
    }

    private WechatPhoneResponse callPhoneNumber(String code, String accessToken)
    {
        try
        {
            return client.getPhoneNumber(accessToken, new WechatPhoneRequest(code));
        }
        catch (Exception e)
        {
            LOG.error("调用微信 getuserphonenumber 失败", e);
            throw new WechatApiException(1202, "微信手机号服务暂不可用", e);
        }
    }

    private WechatAccessToken getAccessToken(boolean forceRefresh)
    {
        if (!forceRefresh)
        {
            WechatAccessToken cached = readCachedAccessToken();
            if (cached != null)
            {
                return cached;
            }
        }

        String lockKey = ACCESS_TOKEN_LOCK_PREFIX + properties.appId();
        String lockValue = UUID.randomUUID().toString();
        Boolean locked = redisTemplate.opsForValue()
                .setIfAbsent(lockKey, lockValue, Duration.ofSeconds(10));
        if (!Boolean.TRUE.equals(locked))
        {
            WechatAccessToken cached = waitForCachedAccessToken();
            if (cached != null)
            {
                return cached;
            }
            throw new WechatApiException(1202, "微信服务繁忙，请稍后重试");
        }

        try
        {
            WechatAccessToken cached = readCachedAccessToken();
            if (cached != null && !forceRefresh)
            {
                return cached;
            }
            return refreshAccessToken(forceRefresh);
        }
        finally
        {
            redisTemplate.execute(UNLOCK_SCRIPT, Collections.singletonList(lockKey), lockValue);
        }
    }

    private WechatAccessToken refreshAccessToken(boolean forceRefresh)
    {
        WechatAccessTokenResponse response;
        try
        {
            response = client.stableToken(new WechatStableTokenRequest(
                    "client_credential", properties.appId(), properties.appSecret(), forceRefresh));
        }
        catch (Exception e)
        {
            LOG.error("调用微信 stable_token 失败", e);
            throw new WechatApiException(1202, "微信服务暂不可用", e);
        }
        if (response == null || response.errCode() != null
                || isBlank(response.accessToken()) || response.expiresIn() == null)
        {
            LOG.warn("微信 Access Token 获取失败, errCode={}, errMsg={}",
                    response == null ? null : response.errCode(),
                    response == null ? null : response.errMsg());
            throw new WechatApiException(1202, "微信服务暂不可用");
        }

        long effectiveSeconds = Math.max(60L,
                response.expiresIn().longValue() - Math.max(0, properties.accessTokenSafetySeconds()));
        Instant expiresAt = Instant.now().plusSeconds(effectiveSeconds);
        WechatAccessToken accessToken = new WechatAccessToken(response.accessToken(), expiresAt);
        try
        {
            redisTemplate.opsForValue().set(
                    accessTokenKey(), objectMapper.writeValueAsString(accessToken),
                    Duration.ofSeconds(effectiveSeconds));
        }
        catch (JsonProcessingException e)
        {
            throw new WechatApiException(1202, "微信凭证缓存失败", e);
        }
        return accessToken;
    }

    private WechatAccessToken readCachedAccessToken()
    {
        try
        {
            String value = redisTemplate.opsForValue().get(accessTokenKey());
            if (value == null || value.isBlank())
            {
                return null;
            }
            WechatAccessToken token = objectMapper.readValue(value, WechatAccessToken.class);
            if (token.expiresAt() == null || token.expiresAt().isBefore(Instant.now().plusSeconds(10)))
            {
                return null;
            }
            return token;
        }
        catch (Exception e)
        {
            LOG.warn("读取微信 Access Token 缓存失败", e);
            return null;
        }
    }

    private WechatAccessToken waitForCachedAccessToken()
    {
        for (int i = 0; i < 10; i++)
        {
            try
            {
                Thread.sleep(100);
            }
            catch (InterruptedException e)
            {
                Thread.currentThread().interrupt();
                return null;
            }
            WechatAccessToken cached = readCachedAccessToken();
            if (cached != null)
            {
                return cached;
            }
        }
        return null;
    }

    private void evictAccessToken()
    {
        redisTemplate.delete(accessTokenKey());
    }

    private boolean isInvalidToken(Integer errCode)
    {
        return errCode != null && ACCESS_TOKEN_INVALID_CODES.contains(String.valueOf(errCode));
    }

    private String accessTokenKey()
    {
        return ACCESS_TOKEN_KEY_PREFIX + properties.appId();
    }

    private boolean isBlank(String value)
    {
        return value == null || value.isBlank();
    }
}
