package com.ruoyi.front;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

/**
 * 联调专用登录（跳过微信 code）：开启后签发 Token，并保存 openid/unionid。
 *
 * <p>入口由 {@code front.dev-login.*} 控制，默认关闭；用例只覆盖联调环境下的行为。</p>
 */
@SpringBootTest(properties = {
        "front.dev-login.enabled=true",
        "front.dev-login.secret=test-secret",
        "front.dev-login.app-id=wx-test-appid" })
@AutoConfigureMockMvc
class DevLoginIntegrationTest
{
    private static final String SECRET_HEADER = "X-Dev-Login-Secret";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final List<String> createdOpenids = new ArrayList<>();

    @AfterEach
    void cleanUp()
    {
        for (String openid : createdOpenids)
        {
            jdbcTemplate.update(
                    "DELETE p FROM pm_user_profile p JOIN pm_user u ON u.id = p.user_id "
                            + "WHERE u.app_id = ? AND u.openid = ?",
                    "wx-test-appid", openid);
            jdbcTemplate.update("DELETE FROM pm_user WHERE app_id = ? AND openid = ?",
                    "wx-test-appid", openid);
        }
        createdOpenids.clear();
    }

    @Test
    @DisplayName("带密钥调用：新建账号并落 openid/unionid，返回可用 Token")
    void createAccountAndIssueToken() throws Exception
    {
        String openid = uniqueOpenid();
        String unionid = "union-" + UUID.randomUUID().toString().substring(0, 8);

        mockMvc.perform(post("/api/v1/auth/dev/login")
                        .header(SECRET_HEADER, "test-secret")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(openid, unionid)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.token").isNotEmpty())
                .andExpect(jsonPath("$.data.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.data.openid").value(openid))
                .andExpect(jsonPath("$.data.unionid").value(unionid))
                .andExpect(jsonPath("$.data.appId").value("wx-test-appid"))
                .andExpect(jsonPath("$.data.created").value(true));

        Map<String, Object> row = jdbcTemplate.queryForMap(
                "SELECT openid, unionid FROM pm_user WHERE app_id = ? AND openid = ?",
                "wx-test-appid", openid);
        org.junit.jupiter.api.Assertions.assertEquals(openid, row.get("openid"));
        org.junit.jupiter.api.Assertions.assertEquals(unionid, row.get("unionid"));
    }

    @Test
    @DisplayName("同一 openid 重复登录复用账号，已有 unionid 不被覆盖")
    void reuseAccountAndKeepUnionid() throws Exception
    {
        String openid = uniqueOpenid();

        mockMvc.perform(post("/api/v1/auth/dev/login")
                        .header(SECRET_HEADER, "test-secret")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(openid, "union-first")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.created").value(true));

        mockMvc.perform(post("/api/v1/auth/dev/login")
                        .header(SECRET_HEADER, "test-secret")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(openid, "union-second")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.created").value(false))
                .andExpect(jsonPath("$.data.unionid").value("union-first"));

        String stored = jdbcTemplate.queryForObject(
                "SELECT unionid FROM pm_user WHERE app_id = ? AND openid = ?",
                String.class, "wx-test-appid", openid);
        org.junit.jupiter.api.Assertions.assertEquals("union-first", stored);
    }

    @Test
    @DisplayName("缺少或错误密钥返回 403/1206，不合规 openid 返回 400/1001")
    void rejectWithoutSecret() throws Exception
    {
        String openid = uniqueOpenid();

        mockMvc.perform(post("/api/v1/auth/dev/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(openid, "")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(1206));

        mockMvc.perform(post("/api/v1/auth/dev/login")
                        .header(SECRET_HEADER, "wrong-secret")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(openid, "")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(1206));

        mockMvc.perform(post("/api/v1/auth/dev/login")
                        .header(SECRET_HEADER, "test-secret")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("ab", "")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(1001));
    }

    private String uniqueOpenid()
    {
        String openid = "devlogin" + UUID.randomUUID().toString().substring(0, 8);
        createdOpenids.add(openid);
        return openid;
    }

    private String body(String openid, String unionid)
    {
        return "{\"openid\":\"" + openid + "\",\"unionid\":\"" + unionid + "\"}";
    }
}
