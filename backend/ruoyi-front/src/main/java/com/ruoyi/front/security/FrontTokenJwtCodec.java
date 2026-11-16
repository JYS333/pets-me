package com.ruoyi.front.security;

import com.ruoyi.front.config.FrontTokenProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.util.Base64;
import java.util.Date;
import java.util.Map;
import javax.crypto.SecretKey;
import org.springframework.stereotype.Component;

/**
 * 小程序 JWT 编解码。JWT 只保存会话标识，不保存 openid 或 unionid。
 */
@Component
public class FrontTokenJwtCodec
{
    private final FrontTokenProperties properties;
    private final SecretKey key;

    public FrontTokenJwtCodec(FrontTokenProperties properties)
    {
        this.properties = properties;
        byte[] keyBytes;
        try
        {
            keyBytes = Base64.getDecoder().decode(properties.secret());
        }
        catch (IllegalArgumentException e)
        {
            throw new IllegalArgumentException("front.token.secret 必须是 Base64 编码", e);
        }
        if (keyBytes.length < 32)
        {
            throw new IllegalArgumentException("front.token.secret 至少需要 256 bit");
        }
        this.key = Keys.hmacShaKeyFor(keyBytes);
    }

    public String createToken(String tokenId, long userId, String appId)
    {
        Map<String, Object> claims = Map.of(
                "jti", tokenId,
                "sub", Long.toString(userId),
                "iss", properties.issuer(),
                "aud", properties.audience(),
                "iat", new Date().toInstant().getEpochSecond(),
                "appId", appId);
        return Jwts.builder().claims(claims).signWith(key).compact();
    }

    public Claims parse(String token)
    {
        Claims claims = Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload();
        if (!properties.issuer().equals(claims.getIssuer())
                || claims.getAudience() == null
                || !claims.getAudience().contains(properties.audience()))
        {
            throw new IllegalArgumentException("token issuer 或 audience 不匹配");
        }
        return claims;
    }
}
