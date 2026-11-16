package com.ruoyi.front.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.ruoyi.front.config.FrontTokenProperties;
import io.jsonwebtoken.Claims;
import java.util.Base64;
import org.junit.jupiter.api.Test;

class FrontTokenJwtCodecTest
{
    @Test
    void shouldCreateAndParseScopedToken()
    {
        FrontTokenProperties properties = new FrontTokenProperties(
                "Authorization", base64Key((byte) 7), "ruoyi-front", "wechat-mini-program", 60, 10);
        FrontTokenJwtCodec codec = new FrontTokenJwtCodec(properties);

        String token = codec.createToken("token-id", 42L, "wx-app");
        Claims claims = codec.parse(token);

        assertEquals("token-id", claims.getId());
        assertEquals("42", claims.getSubject());
        assertEquals("ruoyi-front", claims.getIssuer());
        assertEquals(true, claims.getAudience().contains("wechat-mini-program"));
        assertEquals("wx-app", claims.get("appId"));
    }

    @Test
    void shouldRejectTokenFromDifferentSecret()
    {
        FrontTokenProperties sourceProperties = new FrontTokenProperties(
                "Authorization", base64Key((byte) 7), "ruoyi-front", "wechat-mini-program", 60, 10);
        FrontTokenProperties targetProperties = new FrontTokenProperties(
                "Authorization", base64Key((byte) 8), "ruoyi-front", "wechat-mini-program", 60, 10);
        String token = new FrontTokenJwtCodec(sourceProperties).createToken("token-id", 42L, "wx-app");

        assertThrows(Exception.class, () -> new FrontTokenJwtCodec(targetProperties).parse(token));
    }

    private String base64Key(byte value)
    {
        byte[] key = new byte[32];
        java.util.Arrays.fill(key, value);
        return Base64.getEncoder().encodeToString(key);
    }
}
