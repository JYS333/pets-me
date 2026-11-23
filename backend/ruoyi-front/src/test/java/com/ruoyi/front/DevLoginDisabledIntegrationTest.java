package com.ruoyi.front;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/**
 * 联调专用登录默认关闭：不做任何配置时必须拒绝，避免绕过微信身份校验的入口进入生产。
 */
@SpringBootTest
@AutoConfigureMockMvc
class DevLoginDisabledIntegrationTest
{
    @Autowired
    private MockMvc mockMvc;

    @Test
    @DisplayName("默认配置下联调登录返回 403/1206")
    void disabledByDefault() throws Exception
    {
        mockMvc.perform(post("/api/v1/auth/dev/login")
                        .header("X-Dev-Login-Secret", "anything")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"openid\":\"devlogin0001\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(1206));
    }
}
