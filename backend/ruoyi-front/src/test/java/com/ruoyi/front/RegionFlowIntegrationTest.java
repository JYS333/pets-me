package com.ruoyi.front;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ruoyi.front.domain.entity.PmUser;
import com.ruoyi.front.mapper.PmUserMapper;
import com.ruoyi.front.security.FrontLoginUser;
import com.ruoyi.front.security.IMiniProgramTokenService;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

/**
 * 省市区字典与 IP 归属地端到端：树接口结构、locate 结果，以及帖子落库的省份快照。
 *
 * <p>依赖已执行全部 sql 脚本（含 sql/pets-me-region.sql）的本地 MySQL 与本地 Redis。</p>
 */
@SpringBootTest(properties = {
        "pets.audit.auto-approve=true",
        "pets.media.local-root=target/test-media",
        "pets.media.public-base-url=http://127.0.0.1:8081",
        "pets.region.enabled=true"
})
@AutoConfigureMockMvc
class RegionFlowIntegrationTest
{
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

    private final List<Long> createdUserIds = new ArrayList<>();

    @AfterEach
    void cleanUp()
    {
        for (Long userId : createdUserIds)
        {
            jdbcTemplate.update(
                    "DELETE FROM post_images WHERE post_id IN (SELECT id FROM posts WHERE user_id = ?)", userId);
            jdbcTemplate.update("DELETE FROM audit_tasks WHERE target_type = 'post'"
                    + " AND target_id IN (SELECT id FROM posts WHERE user_id = ?)", userId);
            jdbcTemplate.update("DELETE FROM posts WHERE user_id = ?", userId);
            jdbcTemplate.update("DELETE FROM pm_user_profile WHERE user_id = ?", userId);
            jdbcTemplate.update("DELETE FROM pm_user WHERE id = ?", userId);
        }
        createdUserIds.clear();
    }

    @Test
    @DisplayName("省市区树三层结构与编码齐全，且只含启用项")
    void regionTreeExposesThreeLevelsWithCodes() throws Exception
    {
        MvcResult result = mockMvc.perform(get("/api/v1/regions/tree"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code", org.hamcrest.Matchers.is(0)))
                .andReturn();
        JsonNode data = json(result).path("data");

        // 31 省级行政区 + 台湾/香港/澳门
        org.assertj.core.api.Assertions.assertThat(data.size()).isEqualTo(34);

        JsonNode shanghai = null;
        for (JsonNode province : data)
        {
            if ("上海市".equals(province.path("provinceDesc").asText()))
            {
                shanghai = province;
            }
        }
        org.assertj.core.api.Assertions.assertThat(shanghai).isNotNull();
        assertThatShanghai(shanghai);
    }

    private void assertThatShanghai(JsonNode shanghai)
    {
        org.assertj.core.api.Assertions.assertThat(shanghai.path("provinceCode").asText()).isEqualTo("310000");
        org.assertj.core.api.Assertions.assertThat(shanghai.path("provinceId").asLong()).isPositive();
        JsonNode city = shanghai.path("citys").get(0);
        // 直辖市只有一个地级节点，名称沿用省级名，不再出现「市辖区」
        org.assertj.core.api.Assertions.assertThat(city.path("cityDesc").asText()).isEqualTo("上海市");
        org.assertj.core.api.Assertions.assertThat(city.path("cityCode").asText()).isEqualTo("310100");
        boolean foundJiading = false;
        for (JsonNode county : city.path("countys"))
        {
            if ("310114".equals(county.path("countyCode").asText()))
            {
                org.assertj.core.api.Assertions.assertThat(county.path("countyDesc").asText()).isEqualTo("嘉定区");
                foundJiading = true;
            }
        }
        org.assertj.core.api.Assertions.assertThat(foundJiading).isTrue();
    }

    @Test
    @DisplayName("IP 归属地：国内命中省份，境外/内网 located=false")
    void locateResolvesProvinceFromIp() throws Exception
    {
        mockMvc.perform(get("/api/v1/regions/locate").param("ip", "114.114.114.114"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.located", org.hamcrest.Matchers.is(true)))
                .andExpect(jsonPath("$.data.provinceDesc", org.hamcrest.Matchers.is("江苏省")))
                .andExpect(jsonPath("$.data.provinceCode", org.hamcrest.Matchers.is("320000")));

        mockMvc.perform(get("/api/v1/regions/locate").param("ip", "8.8.8.8"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.located", org.hamcrest.Matchers.is(false)))
                .andExpect(jsonPath("$.data.provinceDesc").doesNotExist());

        mockMvc.perform(get("/api/v1/regions/locate").param("ip", "192.168.1.10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.located", org.hamcrest.Matchers.is(false)));
    }

    @Test
    @DisplayName("发帖按 X-Forwarded-For 记录省份快照，解析不到则留空")
    void createPostRecordsProvinceSnapshot() throws Exception
    {
        long userId = createUser();
        String token = issueToken(userId);
        String fileId = uploadImage(token);

        mockMvc.perform(post("/api/v1/community/posts")
                        .header("Authorization", "Bearer " + token)
                        .header("X-Forwarded-For", "114.114.114.114")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(postBody(fileId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.provinceName", org.hamcrest.Matchers.is("江苏省")));

        Map<String, Object> row = jdbcTemplate.queryForMap("""
                SELECT p.province_id, p.province_name, r.code, r.name
                  FROM posts p LEFT JOIN pm_region r ON r.id = p.province_id
                 WHERE p.user_id = ? ORDER BY p.id DESC LIMIT 1""", userId);
        org.assertj.core.api.Assertions.assertThat(row.get("province_name")).isEqualTo("江苏省");
        org.assertj.core.api.Assertions.assertThat(row.get("code")).isEqualTo("320000");
        org.assertj.core.api.Assertions.assertThat(row.get("name")).isEqualTo("江苏省");

        // 境外 IP：解析不到就不写，不落「未知」占位值
        mockMvc.perform(post("/api/v1/community/posts")
                        .header("Authorization", "Bearer " + token)
                        .header("X-Forwarded-For", "8.8.8.8")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(postBody(fileId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.provinceName").doesNotExist());

        org.assertj.core.api.Assertions.assertThat(jdbcTemplate.queryForObject(
                "SELECT province_id FROM posts WHERE user_id = ? ORDER BY id DESC LIMIT 1", Long.class, userId))
                .isNull();
    }

    // ------------------------------------------------------------------ 辅助

    private String postBody(String fileId)
    {
        return """
                {"content":"周末带它去公园","images":[{"fileId":"%s"}],"tags":["遛狗"],"categoryL1Id":"dog"}
                """.formatted(fileId);
    }

    private Long createUser()
    {
        PmUser user = new PmUser();
        user.setAppId("wx-test");
        user.setOpenid("region-" + UUID.randomUUID());
        user.setStatus(0);
        user.setCreatedAt(LocalDateTime.now());
        user.setUpdatedAt(LocalDateTime.now());
        userMapper.insert(user);
        jdbcTemplate.update("""
                INSERT INTO pm_user_profile (user_id, public_user_no, nickname, avatar_url, bio,
                    gender, is_gender_visible, post_count, like_count, created_vote_count,
                    pet_count, follower_count, following_count, created_at, updated_at)
                VALUES (?, ?, ?, '', '', 0, 0, 0, 0, 0, 0, 0, 0, NOW(3), NOW(3))
                """, user.getId(), "PR" + user.getId(), "归属地测试" + user.getId());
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

    private String uploadImage(String token) throws Exception
    {
        MockMultipartFile file = new MockMultipartFile("file", "photo.png", "image/png", pngBytes());
        MvcResult result = mockMvc.perform(multipart("/api/v1/media/images")
                        .file(file)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        return json(result).path("data").path("fileId").asText();
    }

    private byte[] pngBytes() throws Exception
    {
        BufferedImage image = new BufferedImage(64, 64, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = image.createGraphics();
        try
        {
            graphics.setColor(new Color(0x5C8AE8));
            graphics.fillRect(0, 0, 64, 64);
        }
        finally
        {
            graphics.dispose();
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(image, "png", out);
        return out.toByteArray();
    }

    private JsonNode json(MvcResult result) throws Exception
    {
        return objectMapper.readTree(result.getResponse().getContentAsString(StandardCharsets.UTF_8));
    }
}
