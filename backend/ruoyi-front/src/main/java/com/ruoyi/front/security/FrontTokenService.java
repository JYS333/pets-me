package com.ruoyi.front.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ruoyi.front.config.FrontTokenProperties;
import com.ruoyi.front.domain.query.FrontUserSecurityState;
import com.ruoyi.front.mapper.FrontUserSecurityMapper;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.http.HttpServletRequest;
import java.time.Duration;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

/**
 * 小程序 token 服务。
 *
 * <p>采用 JWT 标识会话 + Redis 保存登录态的方式。JWT 本身不设置过期时间，
 * Redis TTL 是登录态是否有效的权威来源，因此可以在临期时滑动刷新。</p>
 */
@Service
public class FrontTokenService implements IMiniProgramTokenService
{
    private static final Logger LOG = LoggerFactory.getLogger(FrontTokenService.class);
    private static final String TOKEN_KEY_PREFIX = "ruoyi:front:login_tokens:";
    private static final String BEARER_PREFIX = "Bearer ";
    private static final long MILLIS_SECOND = 1000L;
    private static final long MILLIS_MINUTE = 60L * MILLIS_SECOND;

    private final FrontTokenProperties properties;
    private final FrontTokenJwtCodec jwtCodec;
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;
    private final FrontUserSecurityMapper securityMapper;

    public FrontTokenService(
            FrontTokenProperties properties,
            FrontTokenJwtCodec jwtCodec,
            StringRedisTemplate redisTemplate,
            ObjectMapper objectMapper,
            FrontUserSecurityMapper securityMapper)
    {
        this.properties = properties;
        this.jwtCodec = jwtCodec;
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
        this.securityMapper = securityMapper;
    }

    @Override
    public MiniProgramToken issue(FrontLoginUser loginUser)
    {
        String tokenId = UUID.randomUUID().toString();
        loginUser.setTokenId(tokenId);
        refreshToken(loginUser);
        String token = jwtCodec.createToken(tokenId, loginUser.getUserId(), loginUser.getAppId());
        return new MiniProgramToken(token, java.time.Instant.ofEpochMilli(loginUser.getExpireTime()));
    }

    @Override
    public FrontLoginUser getLoginUser(HttpServletRequest request)
    {
        String token = getToken(request);
        if (token == null)
        {
            return null;
        }
        try
        {
            Claims claims = jwtCodec.parse(token);
            String tokenId = claims.getId();
            if (tokenId == null || tokenId.isBlank())
            {
                return null;
            }
            String value = redisTemplate.opsForValue().get(tokenKey(tokenId));
            if (value == null || value.isBlank())
            {
                return null;
            }
            FrontLoginUser loginUser = objectMapper.readValue(value, FrontLoginUser.class);
            if (loginUser.getUserId() == null || loginUser.getStatus() != 0)
            {
                return null;
            }
            FrontUserSecurityState security = securityMapper.selectSecurityState(
                    loginUser.getUserId(), loginUser.getLoginTime());
            if (security == null
                    || security.getStatus() == null
                    || security.getStatus() != 0
                    || Integer.valueOf(1).equals(security.getRevoked()))
            {
                // 管理端封禁或解封后，旧登录态立即失效；同时清理 Redis 残留。
                redisTemplate.delete(tokenKey(tokenId));
                return null;
            }
            return loginUser;
        }
        catch (JwtException | IllegalArgumentException e)
        {
            LOG.debug("小程序 token 校验失败: {}", e.getMessage());
            return null;
        }
        catch (Exception e)
        {
            LOG.warn("读取小程序登录态失败", e);
            return null;
        }
    }

    @Override
    public void verifyToken(FrontLoginUser loginUser)
    {
        long refreshBefore = properties.refreshThresholdMinutes() * MILLIS_MINUTE;
        if (loginUser.getExpireTime() - System.currentTimeMillis() <= refreshBefore)
        {
            refreshToken(loginUser);
        }
    }

    @Override
    public void refreshToken(FrontLoginUser loginUser)
    {
        long now = System.currentTimeMillis();
        long ttlMillis = Duration.ofMinutes(properties.expireMinutes()).toMillis();
        loginUser.setLoginTime(now);
        loginUser.setExpireTime(now + ttlMillis);
        try
        {
            redisTemplate.opsForValue().set(
                    tokenKey(loginUser.getTokenId()),
                    objectMapper.writeValueAsString(loginUser),
                    Duration.ofMillis(ttlMillis));
        }
        catch (Exception e)
        {
            LOG.error("保存小程序登录态失败", e);
            throw new IllegalStateException("保存登录态失败", e);
        }
    }

    private String getToken(HttpServletRequest request)
    {
        String token = request.getHeader(properties.header());
        if (token == null || !token.startsWith(BEARER_PREFIX))
        {
            return null;
        }
        return token.substring(BEARER_PREFIX.length()).trim();
    }

    private String tokenKey(String tokenId)
    {
        return TOKEN_KEY_PREFIX + tokenId;
    }
}
