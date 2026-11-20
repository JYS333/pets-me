package com.ruoyi.front.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ruoyi.front.config.FrontTokenProperties;
import com.ruoyi.front.domain.query.FrontUserSecurityState;
import com.ruoyi.front.mapper.FrontUserSecurityMapper;
import java.util.Base64;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.mock.web.MockHttpServletRequest;

class FrontTokenServiceTest
{
    @Test
    void disabledAccountInvalidatesAndDeletesExistingToken() throws Exception
    {
        FrontTokenProperties properties = new FrontTokenProperties(
                "Authorization", base64Key((byte) 9), "ruoyi-front", "wechat-mini-program", 60, 10);
        FrontTokenJwtCodec codec = new FrontTokenJwtCodec(properties);
        StringRedisTemplate redis = mock(StringRedisTemplate.class);
        @SuppressWarnings("unchecked")
        ValueOperations<String, String> values = mock(ValueOperations.class);
        when(redis.opsForValue()).thenReturn(values);
        FrontUserSecurityMapper securityMapper = mock(FrontUserSecurityMapper.class);
        ObjectMapper objectMapper = new ObjectMapper();
        FrontTokenService service = new FrontTokenService(properties, codec, redis, objectMapper, securityMapper);

        FrontLoginUser loginUser = new FrontLoginUser();
        loginUser.setTokenId("token-id");
        loginUser.setUserId(9L);
        loginUser.setAppId("wx-app");
        loginUser.setLoginTime(System.currentTimeMillis());
        loginUser.setExpireTime(loginUser.getLoginTime() + TimeUnit.MINUTES.toMillis(60));
        loginUser.setStatus(0);
        String token = codec.createToken(loginUser.getTokenId(), loginUser.getUserId(), loginUser.getAppId());
        when(values.get("ruoyi:front:login_tokens:token-id"))
                .thenReturn(objectMapper.writeValueAsString(loginUser));

        FrontUserSecurityState disabled = new FrontUserSecurityState();
        disabled.setStatus(1);
        disabled.setRevoked(1);
        when(securityMapper.selectSecurityState(9L, loginUser.getLoginTime())).thenReturn(disabled);

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer " + token);

        assertThat(service.getLoginUser(request)).isNull();
        verify(redis).delete("ruoyi:front:login_tokens:token-id");
    }

    private String base64Key(byte value)
    {
        byte[] key = new byte[32];
        java.util.Arrays.fill(key, value);
        return Base64.getEncoder().encodeToString(key);
    }
}
