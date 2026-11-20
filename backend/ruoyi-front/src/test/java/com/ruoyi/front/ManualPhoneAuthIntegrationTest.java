package com.ruoyi.front;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ruoyi.front.domain.entity.PmUser;
import com.ruoyi.front.mapper.PmUserMapper;
import com.ruoyi.front.security.FrontLoginUser;
import com.ruoyi.front.security.IMiniProgramTokenService;
import com.ruoyi.pets.domain.entity.PmPhoneWhitelist;
import com.ruoyi.pets.service.auth.PhoneWhitelistService;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

/**
 * 白名单手机号手工认证端到端用例。
 *
 * <p>依赖已执行全部 sql 脚本的本地 MySQL（默认库 pets_me）与本地 Redis。
 * 用例把限流关闭，避免同一 IP/用户的窗口计数让断言不稳定。</p>
 */
@SpringBootTest(properties = {
        "pets.media.local-root=target/test-media",
        "pets.media.public-base-url=http://127.0.0.1:8081",
        "front.rate-limit.enabled=false",
        "front.phone.manual-auth.enabled=true",
        "front.phone.manual-auth.whitelist=13800001111,13900002222" })
@AutoConfigureMockMvc
class ManualPhoneAuthIntegrationTest
{
    private static final String WHITELISTED_PHONE = "13800001111";
    private static final String WHITELISTED_PHONE_OTHER = "13900002222";
    private static final String NOT_WHITELISTED_PHONE = "13700009999";
    /** 数据库白名单（管理端维护）专用号码，不在测试的环境变量白名单里 */
    private static final String DB_WHITELISTED_PHONE = "13700003333";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private PmUserMapper userMapper;

    @Autowired
    private IMiniProgramTokenService tokenService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private PhoneWhitelistService phoneWhitelistService;

    private final List<Long> createdUserIds = new ArrayList<>();

    @AfterEach
    void cleanUp()
    {
        jdbcTemplate.update("DELETE FROM pm_phone_whitelist WHERE phone_masked = ?", "137****3333");
        for (Long userId : createdUserIds)
        {
            jdbcTemplate.update("DELETE FROM pm_phone_auth_logs WHERE user_id = ?", userId);
            jdbcTemplate.update("DELETE FROM pm_user_phone WHERE user_id = ?", userId);
            jdbcTemplate.update("DELETE FROM pm_user_profile WHERE user_id = ?", userId);
            userMapper.deleteById(userId);
        }
        createdUserIds.clear();
    }

    @Test
    void manualAuthRequiresToken() throws Exception
    {
        mockMvc.perform(post("/api/v1/auth/wechat/phone/manual")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"phone\":\"13800001111\"}"))
                .andExpect(jsonPath("$.code").value(1002));
    }

    @Test
    void invalidPhoneFormatIsRejectedAsBadRequest() throws Exception
    {
        long userId = createUser();
        String token = issueToken(userId);

        // 格式校验由控制器参数校验直接拒绝，请求不会进入业务层，因此不产生审计行
        mockMvc.perform(post("/api/v1/auth/wechat/phone/manual")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"phone\":\"12345\"}"))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status()
                        .isBadRequest())
                .andExpect(jsonPath("$.code").value(1001))
                .andExpect(jsonPath("$.msg").value("请求参数错误"));

        assertThat(phoneRows(userId)).isZero();
        assertThat(auditResults(userId)).isEmpty();
        assertThat(sessionPhoneBound(token)).isFalse();
    }

    @Test
    void phoneOutsideWhitelistIsForbiddenWith1203() throws Exception
    {
        long userId = createUser();
        String token = issueToken(userId);

        MvcResult result = mockMvc.perform(post("/api/v1/auth/wechat/phone/manual")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"phone\":\"" + NOT_WHITELISTED_PHONE + "\"}"))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status()
                        .isForbidden())
                .andExpect(jsonPath("$.code").value(1203))
                .andReturn();

        String message = json(result).path("msg").asText();
        assertThat(message).isEqualTo("手机号不在白名单内，请联系管理员开通");
        assertThat(auditResults(userId)).containsExactly("not_whitelisted");
        assertThat(phoneRows(userId)).isZero();
        assertThat(sessionPhoneBound(token)).isFalse();
    }

    @Test
    void whitelistedPhoneBindsAndRefreshesTokenState() throws Exception
    {
        long userId = createUser();
        String token = issueToken(userId);

        mockMvc.perform(post("/api/v1/auth/wechat/phone/manual")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"phone\":\"" + WHITELISTED_PHONE + "\"}"))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.phoneBound").value(true))
                .andExpect(jsonPath("$.data.phoneMasked").value("138****1111"))
                .andExpect(jsonPath("$.data.authorizedAt").isNotEmpty());

        assertThat(phoneRows(userId)).isEqualTo(1);
        assertThat(auditResults(userId)).containsExactly("success");
        // 手工认证成功后必须刷新当前 Token 的手机号绑定状态，业务动作无需重新登录
        assertThat(sessionPhoneBound(token)).isTrue();

        Map<String, Object> row = jdbcTemplate.queryForMap(
                "SELECT country_code, phone_hash, authorized_at FROM pm_user_phone WHERE user_id = ?", userId);
        assertThat(row.get("country_code")).isEqualTo("86");
        assertThat(row.get("phone_hash")).isNotNull();
        assertThat(row.get("authorized_at")).isNotNull();
        // 审计表只允许保存脱敏值与 HMAC 索引
        Map<String, Object> audit = jdbcTemplate.queryForMap(
                "SELECT phone_masked, phone_hash, channel FROM pm_phone_auth_logs WHERE user_id = ?", userId);
        assertThat(audit.get("phone_masked")).isEqualTo("138****1111");
        assertThat(audit.get("phone_hash")).isEqualTo(row.get("phone_hash"));
        assertThat(audit.get("channel")).isEqualTo("manual");
    }

    @Test
    void repeatedManualAuthIsIdempotentAndSwitchesPhone() throws Exception
    {
        long userId = createUser();
        String token = issueToken(userId);

        bind(token, WHITELISTED_PHONE);
        String firstHash = currentPhoneHash(userId);
        bind(token, WHITELISTED_PHONE);
        assertThat(currentPhoneHash(userId)).isEqualTo(firstHash);
        bind(token, WHITELISTED_PHONE_OTHER);

        assertThat(phoneRows(userId)).isEqualTo(1);
        assertThat(auditResults(userId)).containsExactly("success", "success", "success");
        assertThat(currentPhoneHash(userId)).isNotEqualTo(firstHash);
    }

    @Test
    void phoneAlreadyBoundToAnotherUserIsConflict() throws Exception
    {
        long firstUser = createUser();
        long secondUser = createUser();
        bind(issueToken(firstUser), WHITELISTED_PHONE);

        mockMvc.perform(post("/api/v1/auth/wechat/phone/manual")
                        .header("Authorization", "Bearer " + issueToken(secondUser))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"phone\":\"" + WHITELISTED_PHONE + "\"}"))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status()
                        .isConflict())
                .andExpect(jsonPath("$.code").value(1205))
                .andExpect(jsonPath("$.msg").value("该手机号已被其他账号绑定"));

        assertThat(phoneRows(secondUser)).isZero();
        assertThat(auditResults(secondUser)).containsExactly("phone_taken");
    }

    @Test
    void databaseWhitelistEntryIsHonouredAndRespectsEnabledFlag() throws Exception
    {
        long userId = createUser();
        String token = issueToken(userId);
        PmPhoneWhitelist added = phoneWhitelistService.add(DB_WHITELISTED_PHONE, "端到端测试", null, 1L);

        assertThat(added.getPhoneMasked()).isEqualTo("137****3333");
        assertThat(added.getEnabled()).isTrue();

        // 管理端维护的数据库白名单不需要重启即可生效
        bind(token, DB_WHITELISTED_PHONE);
        assertThat(phoneRows(userId)).isEqualTo(1);
        assertThat(sessionPhoneBound(token)).isTrue();

        // 停用后同号不再放行
        long anotherUser = createUser();
        phoneWhitelistService.update(added.getId(), "端到端测试", false, null, 1L);
        mockMvc.perform(post("/api/v1/auth/wechat/phone/manual")
                        .header("Authorization", "Bearer " + issueToken(anotherUser))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"phone\":\"" + DB_WHITELISTED_PHONE + "\"}"))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status()
                        .isForbidden())
                .andExpect(jsonPath("$.code").value(1203));

        assertThat(phoneRows(anotherUser)).isZero();
        assertThat(auditResults(anotherUser)).containsExactly("not_whitelisted");
    }

    @Test
    void duplicateWhitelistEntryIsRejected() 
    {
        phoneWhitelistService.add(DB_WHITELISTED_PHONE, "第一次新增", null, 1L);

        assertThatThrownBy(() -> phoneWhitelistService.add(DB_WHITELISTED_PHONE, "重复新增", null, 1L))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("已在白名单中");
    }

    @Test
    void disabledAccountCannotBindPhone() throws Exception
    {
        long userId = createUser();
        String token = issueToken(userId);
        jdbcTemplate.update("UPDATE pm_user SET status = 1 WHERE id = ?", userId);

        // 管理端封禁后登录态即时失效：Token 校验阶段就拒绝（401/1002），
        // 请求不会进入手机号认证服务，因此不会产生 phone/manual 审计行；
        // 重新登录时由 WhchatAuthServiceImpl 返回 403/1003。
        mockMvc.perform(post("/api/v1/auth/wechat/phone/manual")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"phone\":\"" + WHITELISTED_PHONE + "\"}"))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status()
                        .isUnauthorized())
                .andExpect(jsonPath("$.code").value(1002));

        assertThat(phoneRows(userId)).isZero();
    }

    private void bind(String token, String phone) throws Exception
    {
        mockMvc.perform(post("/api/v1/auth/wechat/phone/manual")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"phone\":\"" + phone + "\"}"))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isOk())
                .andExpect(jsonPath("$.code").value(0));
    }

    private boolean sessionPhoneBound(String token) throws Exception
    {
        MvcResult result = mockMvc.perform(get("/api/v1/auth/session")
                        .header("Authorization", "Bearer " + token))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isOk())
                .andReturn();
        return json(result).path("data").path("phoneBound").asBoolean();
    }

    private List<String> auditResults(long userId)
    {
        return jdbcTemplate.queryForList(
                "SELECT result FROM pm_phone_auth_logs WHERE user_id = ? ORDER BY id", String.class, userId);
    }

    private String currentPhoneHash(long userId)
    {
        return jdbcTemplate.queryForObject(
                "SELECT phone_hash FROM pm_user_phone WHERE user_id = ?", String.class, userId);
    }

    private int phoneRows(long userId)
    {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM pm_user_phone WHERE user_id = ?", Integer.class, userId);
        return count == null ? 0 : count;
    }

    private long createUser()
    {
        PmUser user = new PmUser();
        user.setAppId("wx-test");
        user.setOpenid("pets-phone-" + UUID.randomUUID());
        user.setStatus(0);
        user.setCreatedAt(LocalDateTime.now());
        user.setUpdatedAt(LocalDateTime.now());
        userMapper.insert(user);
        jdbcTemplate.update("""
                INSERT INTO pm_user_profile (user_id, public_user_no, nickname, avatar_url, bio,
                    gender, is_gender_visible, post_count, like_count, created_vote_count,
                    pet_count, follower_count, following_count, created_at, updated_at)
                VALUES (?, ?, ?, '', '', 0, 0, 0, 0, 0, 0, 0, 0, NOW(3), NOW(3))
                """, user.getId(), "PP" + user.getId(), "认证测试用户" + user.getId());
        createdUserIds.add(user.getId());
        return user.getId();
    }

    private String issueToken(long userId)
    {
        FrontLoginUser loginUser = new FrontLoginUser();
        loginUser.setUserId(userId);
        loginUser.setAppId("wx-test");
        loginUser.setStatus(0);
        loginUser.setPhoneBound(false);
        return tokenService.issue(loginUser).value();
    }

    private JsonNode json(MvcResult result) throws Exception
    {
        return objectMapper.readTree(result.getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8));
    }
}
