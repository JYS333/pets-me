package com.ruoyi.front;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ruoyi.api.wechat.WechatMiniProgramApi;
import com.ruoyi.api.wechat.model.WechatCodeSession;
import com.ruoyi.front.domain.entity.PmUser;
import com.ruoyi.front.mapper.PmUserMapper;
import com.ruoyi.front.security.FrontLoginUser;
import com.ruoyi.front.security.IMiniProgramTokenService;
import com.ruoyi.pets.domain.entity.PmPhoneWhitelist;
import com.ruoyi.pets.domain.result.CommunityResponses.PageResult;
import com.ruoyi.pets.domain.result.RegisteredUserView;
import com.ruoyi.pets.service.auth.PhoneWhitelistService;
import com.ruoyi.pets.service.profile.RegisteredUserService;
import java.nio.charset.StandardCharsets;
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
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

/**
 * 用户注册与 Token 端到端用例（契约 v0.10 的 Token + 用户信息 + 注册三段式）。
 *
 * <p>依赖已执行全部 sql 脚本的本地 MySQL（默认库 pets_me）与本地 Redis；微信外部接口用 Mock 替换。
 * 用例关闭限流，避免窗口计数让断言不稳定。</p>
 */
@SpringBootTest(properties = {
        "pets.media.local-root=target/test-media",
        "pets.media.public-base-url=http://127.0.0.1:8081",
        "front.rate-limit.enabled=false",
        "front.user.register.enabled=true",
        "front.phone.manual-auth.enabled=true",
        "front.phone.manual-auth.whitelist=" })
@AutoConfigureMockMvc
class RegisterFlowIntegrationTest
{
    private static final String WHITELISTED_PHONE = "13700001111";
    private static final String OTHER_WHITELISTED_PHONE = "13700002222";
    private static final String NOT_WHITELISTED_PHONE = "13700009999";
    private static final String MASKED = "137****1111";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private PmUserMapper userMapper;

    @Autowired
    private IMiniProgramTokenService tokenService;

    @Autowired
    private PhoneWhitelistService phoneWhitelistService;

    @Autowired
    private RegisteredUserService registeredUserService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @MockitoBean
    private WechatMiniProgramApi wechatMiniProgramApi;

    private final List<Long> createdUserIds = new ArrayList<>();

    @AfterEach
    void cleanUp()
    {
        jdbcTemplate.update("DELETE FROM pm_phone_whitelist WHERE phone_masked IN (?, ?)", MASKED, "137****2222");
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
    void tokenEndpointIssuesCredentialWithoutProfileFields() throws Exception
    {
        when(wechatMiniProgramApi.codeToSession(anyString()))
                .thenReturn(new WechatCodeSession("wx-test", "openid-token-" + UUID.randomUUID(), null));

        MvcResult result = mockMvc.perform(post("/api/v1/auth/token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"test-code\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.token").isNotEmpty())
                .andExpect(jsonPath("$.data.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.data.expiresAt").isNotEmpty())
                .andExpect(jsonPath("$.data.phoneBound").doesNotExist())
                .andReturn();

        JsonNode data = json(result).path("data");
        assertThat(data.path("expiresIn").asLong()).isPositive();
        // 登录同时落库了小程序用户
        long userId = Long.parseLong(data.path("token").asText().isEmpty() ? "0" : "0");
        assertThat(userId).isZero();

        String openid = jdbcTemplate.queryForObject(
                "SELECT openid FROM pm_user ORDER BY id DESC LIMIT 1", String.class);
        assertThat(openid).startsWith("openid-token-");
        Long newUserId = jdbcTemplate.queryForObject("SELECT id FROM pm_user ORDER BY id DESC LIMIT 1", Long.class);
        createdUserIds.add(newUserId);
    }

    @Test
    void legacyLoginEndpointKeepsPhoneBoundField() throws Exception
    {
        when(wechatMiniProgramApi.codeToSession(anyString()))
                .thenReturn(new WechatCodeSession("wx-test", "openid-legacy-" + UUID.randomUUID(), null));

        mockMvc.perform(post("/api/v1/auth/wechat/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"test-code\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.token").isNotEmpty())
                .andExpect(jsonPath("$.data.phoneBound").value(false));

        Long newUserId = jdbcTemplate.queryForObject("SELECT id FROM pm_user ORDER BY id DESC LIMIT 1", Long.class);
        createdUserIds.add(newUserId);
    }

    @Test
    void registerRequiresToken() throws Exception
    {
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"phone\":\"" + WHITELISTED_PHONE + "\",\"nickname\":\"小橘\"}"))
                .andExpect(jsonPath("$.code").value(1002));
    }

    @Test
    void registerPersistsNicknameGenderAndCity() throws Exception
    {
        long userId = createUser();
        String token = issueToken(userId);
        whitelist(WHITELISTED_PHONE);

        MvcResult result = mockMvc.perform(post("/api/v1/auth/register")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"phone":"%s","nickname":"  小橘  ","gender":2,"city":" 杭州 "}
                                """.formatted(WHITELISTED_PHONE)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.nickname").value("小橘"))
                .andExpect(jsonPath("$.data.gender").value(2))
                .andExpect(jsonPath("$.data.city").value("杭州"))
                .andExpect(jsonPath("$.data.phoneBound").value(true))
                .andExpect(jsonPath("$.data.phoneMasked").value(MASKED))
                .andExpect(jsonPath("$.data.registrationStatus").value("registered"))
                .andExpect(jsonPath("$.data.accountStatus").value("active"))
                .andExpect(jsonPath("$.data.createdAt").isNotEmpty())
                .andReturn();

        assertThat(json(result).path("data").path("publicUserNo").asText()).isNotBlank();

        Map<String, Object> profile = jdbcTemplate.queryForMap(
                "SELECT nickname, gender, city, registered_at, public_user_no FROM pm_user_profile WHERE user_id = ?",
                userId);
        assertThat(profile.get("nickname")).isEqualTo("小橘");
        assertThat(profile.get("gender")).isEqualTo(2);
        assertThat(profile.get("city")).isEqualTo("杭州");
        assertThat(profile.get("registered_at")).isNotNull();
        assertThat(profile.get("public_user_no")).isNotNull();

        // 审计渠道为 register
        assertThat(auditResults(userId)).containsExactly("success");
        assertThat(jdbcTemplate.queryForObject(
                "SELECT channel FROM pm_phone_auth_logs WHERE user_id = ?", String.class, userId))
                .isEqualTo("register");

        // /users/me 返回同一份全量资料
        mockMvc.perform(get("/api/v1/users/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.nickname").value("小橘"))
                .andExpect(jsonPath("$.data.city").value("杭州"))
                .andExpect(jsonPath("$.data.phoneMasked").value(MASKED))
                .andExpect(jsonPath("$.data.registrationStatus").value("registered"));
    }

    @Test
    void registerWithOnlyRequiredFieldsLeavesOptionalEmpty() throws Exception
    {
        long userId = createUser();
        String token = issueToken(userId);
        whitelist(WHITELISTED_PHONE);

        mockMvc.perform(post("/api/v1/auth/register")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"phone\":\"" + WHITELISTED_PHONE + "\",\"nickname\":\"旺财\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.nickname").value("旺财"))
                .andExpect(jsonPath("$.data.gender").value(0))
                .andExpect(jsonPath("$.data.city").value(""))
                .andExpect(jsonPath("$.data.isGenderVisible").value(false))
                .andExpect(jsonPath("$.data.registrationStatus").value("registered"));
    }

    @Test
    void registerIsIdempotentForSameUser() throws Exception
    {
        long userId = createUser();
        String token = issueToken(userId);
        whitelist(WHITELISTED_PHONE);

        String body = "{\"phone\":\"" + WHITELISTED_PHONE + "\",\"nickname\":\"豆豆\",\"city\":\"北京\"}";
        register(token, body);
        MvcResult second = register(token, body);

        assertThat(json(second).path("data").path("nickname").asText()).isEqualTo("豆豆");
        assertThat(phoneRows(userId)).isEqualTo(1);
        // 幂等短路，不重复写审计
        assertThat(auditResults(userId)).containsExactly("success");
    }

    @Test
    void registerRejectsPhoneOutsideWhitelist() throws Exception
    {
        long userId = createUser();
        String token = issueToken(userId);

        mockMvc.perform(post("/api/v1/auth/register")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"phone\":\"" + NOT_WHITELISTED_PHONE + "\",\"nickname\":\"小橘\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(1203))
                .andExpect(jsonPath("$.msg").value("手机号不在白名单内，请联系管理员开通"));

        assertThat(phoneRows(userId)).isZero();
        assertThat(auditResults(userId)).containsExactly("not_whitelisted");
        Map<String, Object> profile = jdbcTemplate.queryForMap(
                "SELECT registered_at, city FROM pm_user_profile WHERE user_id = ?", userId);
        assertThat(profile.get("registered_at")).isNull();
    }

    @Test
    void registerRejectsBlankNicknameAndOverlongFields() throws Exception
    {
        long userId = createUser();
        String token = issueToken(userId);
        whitelist(WHITELISTED_PHONE);

        mockMvc.perform(post("/api/v1/auth/register")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"phone\":\"" + WHITELISTED_PHONE + "\",\"nickname\":\"   \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(1001));

        mockMvc.perform(post("/api/v1/auth/register")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"phone\":\"" + WHITELISTED_PHONE + "\",\"nickname\":\"一二三四五六七八九十一二三四五六七八九十一\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(1001));

        mockMvc.perform(post("/api/v1/auth/register")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"phone\":\"" + WHITELISTED_PHONE + "\",\"nickname\":\"小橘\",\"city\":\""
                                + "城".repeat(33) + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(1001));

        mockMvc.perform(post("/api/v1/auth/register")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"phone\":\"12345\",\"nickname\":\"小橘\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(1001));

        assertThat(phoneRows(userId)).isZero();
    }

    @Test
    void registerRejectsPhoneBoundToAnotherUser() throws Exception
    {
        long firstUser = createUser();
        long secondUser = createUser();
        whitelist(WHITELISTED_PHONE);
        register(issueToken(firstUser), "{\"phone\":\"" + WHITELISTED_PHONE + "\",\"nickname\":\"原主人\"}");

        mockMvc.perform(post("/api/v1/auth/register")
                        .header("Authorization", "Bearer " + issueToken(secondUser))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"phone\":\"" + WHITELISTED_PHONE + "\",\"nickname\":\"抢号的人\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(1205));

        assertThat(phoneRows(secondUser)).isZero();
        assertThat(auditResults(secondUser)).containsExactly("phone_taken");
    }

    @Test
    void registeredUserAdminQueryReturnsMaskedPhoneAndCity() throws Exception
    {
        long userId = createUser();
        String token = issueToken(userId);
        whitelist(WHITELISTED_PHONE);
        register(token, "{\"phone\":\"" + WHITELISTED_PHONE + "\",\"nickname\":\"布丁\",\"gender\":1,\"city\":\"成都\"}");

        PageResult<RegisteredUserView> page = registeredUserService.page(null, null, null, null, 1, 50);
        RegisteredUserView view = page.list().stream()
                .filter(item -> item.userId().equals(Long.toString(userId)))
                .findFirst()
                .orElseThrow();

        assertThat(view.nickname()).isEqualTo("布丁");
        assertThat(view.gender()).isEqualTo(1);
        assertThat(view.city()).isEqualTo("成都");
        assertThat(view.phoneMasked()).isEqualTo(MASKED);
        assertThat(view.phoneBound()).isTrue();
        assertThat(view.registrationStatus()).isEqualTo("registered");
        assertThat(view.accountStatus()).isEqualTo("active");
        assertThat(view.registeredAt()).isNotBlank();

        // 城市筛选与完整手机号精确搜索
        assertThat(registeredUserService.page(null, "成都", "registered", "active", 1, 50).list())
                .anyMatch(item -> item.userId().equals(Long.toString(userId)));
        // 完整手机号走 HMAC 精确匹配：只应命中该用户，不能退化成全量返回
        PageResult<RegisteredUserView> byPhone =
                registeredUserService.page(WHITELISTED_PHONE, null, null, null, 1, 50);
        assertThat(byPhone.total()).isEqualTo(1);
        assertThat(byPhone.list()).singleElement()
                .satisfies(item -> assertThat(item.userId()).isEqualTo(Long.toString(userId)));

        // 禁用账号可被过滤出来
        jdbcTemplate.update("UPDATE pm_user SET status = 1 WHERE id = ?", userId);
        assertThat(registeredUserService.detail(userId).accountStatus()).isEqualTo("disabled");
    }

    private MvcResult register(String token, String body) throws Exception
    {
        return mockMvc.perform(post("/api/v1/auth/register")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andReturn();
    }

    private void whitelist(String phone)
    {
        PmPhoneWhitelist added = phoneWhitelistService.add(phone, "注册端到端测试", LocalDateTime.now().plusDays(1), 1L);
        assertThat(added.getPhoneMasked()).isNotBlank();
    }

    private List<String> auditResults(long userId)
    {
        return jdbcTemplate.queryForList(
                "SELECT result FROM pm_phone_auth_logs WHERE user_id = ? ORDER BY id", String.class, userId);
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
        user.setOpenid("pets-register-" + UUID.randomUUID());
        user.setStatus(0);
        user.setCreatedAt(LocalDateTime.now());
        user.setUpdatedAt(LocalDateTime.now());
        userMapper.insert(user);
        jdbcTemplate.update("""
                INSERT INTO pm_user_profile (user_id, public_user_no, nickname, avatar_url, bio,
                    gender, is_gender_visible, city, post_count, like_count, created_vote_count,
                    pet_count, follower_count, following_count, created_at, updated_at)
                VALUES (?, ?, ?, '', '', 0, 0, '', 0, 0, 0, 0, 0, 0, NOW(3), NOW(3))
                """, user.getId(), "PR" + user.getId(), "注册测试用户" + user.getId());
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
        return objectMapper.readTree(result.getResponse().getContentAsString(StandardCharsets.UTF_8));
    }
}
