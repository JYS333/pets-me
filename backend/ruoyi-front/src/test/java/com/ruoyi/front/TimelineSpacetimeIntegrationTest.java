package com.ruoyi.front;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ruoyi.front.domain.entity.PmUser;
import com.ruoyi.front.mapper.PmUserMapper;
import com.ruoyi.front.security.FrontLoginUser;
import com.ruoyi.front.security.IMiniProgramTokenService;
import com.ruoyi.pets.mapper.PmUserProfileMapper;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.AfterEach;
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
 * 错位时空时间线分组（共享契约 v0.26 §5.30.0/§5.30.4/§5.30.6）端到端回归。
 *
 * <p>覆盖：原子建组/入组、整组倒序读取、按查看者可见数量隐藏入口、照顾记录不得入组、
 * 关联源越权拒绝、删除后不足 2 条自动解散，以及主时间线不再用 created_at 参与排序。</p>
 *
 * <p>依赖已执行全部 sql 脚本的本地 MySQL（默认库 pets_me）与本地 Redis。</p>
 */
@SpringBootTest(properties = {
        "pets.audit.auto-approve=true",
        "pets.media.local-root=target/test-media",
        "pets.media.public-base-url=http://127.0.0.1:8081"
})
@AutoConfigureMockMvc
class TimelineSpacetimeIntegrationTest
{
    private static final int SPACETIME_SOURCE_INVALID = 4010;

    private static final int SPACETIME_GROUP_NOT_FOUND = 4011;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private PmUserMapper userMapper;

    @Autowired
    private PmUserProfileMapper profileMapper;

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
            jdbcTemplate.update("""
                    DELETE FROM pet_timeline_photos WHERE timeline_event_id IN (
                        SELECT id FROM pet_timeline_events WHERE pet_id IN (
                            SELECT id FROM pets WHERE admin_user_id = ?))""", userId);
            jdbcTemplate.update("""
                    DELETE FROM pet_timeline_events WHERE pet_id IN (
                        SELECT id FROM pets WHERE admin_user_id = ?)""", userId);
            jdbcTemplate.update("""
                    DELETE FROM pet_care_member_logs WHERE pet_id IN (
                        SELECT id FROM pets WHERE admin_user_id = ?)""", userId);
            jdbcTemplate.update("""
                    DELETE FROM pet_care_members WHERE pet_id IN (
                        SELECT id FROM pets WHERE admin_user_id = ?)""", userId);
            jdbcTemplate.update("""
                    DELETE FROM pet_care_records WHERE pet_id IN (
                        SELECT id FROM pets WHERE admin_user_id = ?)""", userId);
            jdbcTemplate.update("""
                    DELETE FROM pet_photos WHERE pet_id IN (
                        SELECT id FROM pets WHERE admin_user_id = ?)""", userId);
            jdbcTemplate.update("""
                    DELETE FROM pet_photo_walls WHERE pet_id IN (
                        SELECT id FROM pets WHERE admin_user_id = ?)""", userId);
            jdbcTemplate.update("""
                    DELETE FROM pet_avatar_configs WHERE pet_id IN (
                        SELECT id FROM pets WHERE admin_user_id = ?)""", userId);
            jdbcTemplate.update("DELETE FROM pets WHERE admin_user_id = ?", userId);
            jdbcTemplate.update("DELETE FROM pet_care_members WHERE user_id = ?", userId);
            jdbcTemplate.update("DELETE FROM pet_care_member_logs WHERE user_id = ?", userId);
            jdbcTemplate.update("DELETE FROM media_cleanup_tasks WHERE object_key IN ("
                    + "SELECT object_key FROM media_files WHERE owner_user_id = ?)", userId);
            jdbcTemplate.update("DELETE FROM media_files WHERE owner_user_id = ?", userId);
            profileMapper.deleteById(userId);
            userMapper.deleteById(userId);
        }
        createdUserIds.clear();
    }

    @Test
    void spacetimeGroupLifecycle() throws Exception
    {
        long ownerId = createUser();
        long memberId = createUser();
        String ownerToken = issueToken(ownerId);
        String memberToken = issueToken(memberId);
        String petId = createPet(ownerToken);
        bindMember(ownerToken, petId, memberId);

        // 主管理员先建一条普通手写记录
        String firstId = createNode(ownerToken, petId, """
                {"title":"第一次出门","body":"有点紧张","photos":[],
                 "occurredAt":"2026-11-01T10:00:00","visibility":"public"}
                """).path("data").path("id").asText();
        assertThat(field(ownerToken, petId, firstId, "spacetimeGroupId").isNull()).isTrue();

        // 共同养护成员无权把别人的记录当关联源
        mockMvc.perform(post("/api/v1/pets/" + petId + "/timeline/nodes")
                        .header("Authorization", "Bearer " + memberToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"同一天在家的它","body":"","photos":[],
                                 "occurredAt":"2026-11-01T10:00:00","visibility":"public",
                                 "spacetimeSourceId":"%s"}
                                """.formatted(firstId)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code", org.hamcrest.Matchers.is(SPACETIME_SOURCE_INVALID)));

        // 非数字关联源同样按关联非法处理
        mockMvc.perform(post("/api/v1/pets/" + petId + "/timeline/nodes")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"坏关联","body":"","photos":[],
                                 "occurredAt":"2026-11-01T10:00:00","visibility":"public",
                                 "spacetimeSourceId":"not-a-number"}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code", org.hamcrest.Matchers.is(SPACETIME_SOURCE_INVALID)));

        // 同一发生时间关联建组：来源未分组时新建组并回填来源记录
        JsonNode second = createNode(ownerToken, petId, """
                {"title":"同一天在家","body":"","photos":[],
                 "occurredAt":"2026-11-01T10:00:00","visibility":"public",
                 "spacetimeSourceId":"%s"}
                """.formatted(firstId)).path("data");
        String groupId = second.path("spacetimeGroupId").asText();
        assertThat(groupId).isNotBlank();
        assertThat(second.path("spacetimeVisibleCount").asInt()).isEqualTo(2);
        String secondId = second.path("id").asText();
        assertThat(field(ownerToken, petId, firstId, "spacetimeGroupId").asText()).isEqualTo(groupId);

        // 已分组的来源直接入组，组内记录数随之增长
        JsonNode third = createNode(ownerToken, petId, """
                {"title":"第二天在家","body":"","photos":[],
                 "occurredAt":"2026-11-02T10:00:00","visibility":"private",
                 "spacetimeSourceId":"%s"}
                """.formatted(secondId)).path("data");
        String thirdId = third.path("id").asText();
        assertThat(third.path("spacetimeGroupId").asText()).isEqualTo(groupId);
        assertThat(third.path("spacetimeVisibleCount").asInt()).isEqualTo(3);

        // 主时间线：occurred_at DESC, id DESC，同一发生时间不按 created_at 排序
        JsonNode events = timeline(ownerToken, petId).path("data").path("events");
        assertThat(events.size()).isEqualTo(3);
        assertThat(events.get(0).path("id").asText()).isEqualTo(thirdId);
        assertThat(events.get(1).path("id").asText()).isEqualTo(secondId);
        assertThat(events.get(2).path("id").asText()).isEqualTo(firstId);
        assertThat(events.get(2).path("spacetimeVisibleCount").asInt()).isEqualTo(3);

        // 整组读取：最新记录置顶，任意成员打开同一组返回一致内容
        mockMvc.perform(get("/api/v1/pets/" + petId + "/timeline/spacetime-groups/" + groupId)
                        .header("Authorization", "Bearer " + memberToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id", org.hamcrest.Matchers.is(groupId)))
                .andExpect(jsonPath("$.data.petId", org.hamcrest.Matchers.is(petId)))
                .andExpect(jsonPath("$.data.events.length()", org.hamcrest.Matchers.is(3)))
                .andExpect(jsonPath("$.data.events[0].id", org.hamcrest.Matchers.is(thirdId)))
                .andExpect(jsonPath("$.data.events[2].id", org.hamcrest.Matchers.is(firstId)))
                .andExpect(jsonPath("$.data.events[0].spacetimeVisibleCount",
                        org.hamcrest.Matchers.is(3)));

        // 访客：时间线总开关打开后才按单条 visibility 过滤，两条公开记录仍可整组读取
        mockMvc.perform(patch("/api/v1/pets/" + petId + "/timeline/settings")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"timelinePublic\":true}"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/pets/" + petId + "/timeline/spacetime-groups/" + groupId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.events.length()", org.hamcrest.Matchers.is(2)));

        // 访客只剩一条可见记录时：隐藏入口并整组读取返回不存在
        mockMvc.perform(patch("/api/v1/pets/" + petId + "/timeline/nodes/" + secondId + "/visibility")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"visibility\":\"private\"}"))
                .andExpect(status().isOk());

        JsonNode visitorTimeline = timeline(null, petId).path("data").path("events");
        assertThat(visitorTimeline.size()).isEqualTo(1);
        assertThat(visitorTimeline.get(0).path("id").asText()).isEqualTo(firstId);
        assertThat(visitorTimeline.get(0).path("spacetimeGroupId").isNull()).isTrue();
        assertThat(visitorTimeline.get(0).path("spacetimeVisibleCount").asInt()).isZero();

        mockMvc.perform(get("/api/v1/pets/" + petId + "/timeline/spacetime-groups/" + groupId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code", org.hamcrest.Matchers.is(SPACETIME_GROUP_NOT_FOUND)));

        // 主管理员仍能看到整组 3 条，可见性调整不解散组
        mockMvc.perform(get("/api/v1/pets/" + petId + "/timeline/spacetime-groups/" + groupId)
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.events.length()", org.hamcrest.Matchers.is(3)));

        // 照顾记录投影不得作为错位时空来源
        String careEventId = createCareRecord(ownerToken, petId);
        mockMvc.perform(post("/api/v1/pets/" + petId + "/timeline/nodes")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"照顾记录不能入组","body":"","photos":[],
                                 "occurredAt":"2026-11-03T10:00:00","visibility":"public",
                                 "spacetimeSourceId":"%s"}
                                """.formatted(careEventId)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code", org.hamcrest.Matchers.is(SPACETIME_SOURCE_INVALID)));

        // 删除组内记录但仍有 2 条时保留原组
        deleteNode(ownerToken, petId, thirdId);
        assertThat(field(ownerToken, petId, firstId, "spacetimeGroupId").asText()).isEqualTo(groupId);
        mockMvc.perform(get("/api/v1/pets/" + petId + "/timeline/spacetime-groups/" + groupId)
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.events.length()", org.hamcrest.Matchers.is(2)));

        // 只剩 1 条时自动解散：剩余记录分组清空，组不再可读
        deleteNode(ownerToken, petId, secondId);
        assertThat(field(ownerToken, petId, firstId, "spacetimeGroupId").isNull()).isTrue();
        mockMvc.perform(get("/api/v1/pets/" + petId + "/timeline/spacetime-groups/" + groupId)
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code", org.hamcrest.Matchers.is(SPACETIME_GROUP_NOT_FOUND)));

        // 已解散的组不再出现在主时间线上
        JsonNode afterDissolve = timeline(ownerToken, petId).path("data").path("events");
        for (JsonNode event : afterDissolve)
        {
            assertThat(event.path("spacetimeGroupId").isNull()).isTrue();
            assertThat(event.path("spacetimeVisibleCount").asInt()).isZero();
        }
    }

    // ------------------------------------------------------------------ 辅助

    private JsonNode createNode(String token, String petId, String body) throws Exception
    {
        MvcResult result = mockMvc.perform(post("/api/v1/pets/" + petId + "/timeline/nodes")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andReturn();
        return json(result);
    }

    private void deleteNode(String token, String petId, String nodeId) throws Exception
    {
        mockMvc.perform(delete("/api/v1/pets/" + petId + "/timeline/nodes/" + nodeId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }

    private JsonNode timeline(String token, String petId) throws Exception
    {
        var request = get("/api/v1/pets/" + petId + "/timeline");
        if (token != null)
        {
            request = request.header("Authorization", "Bearer " + token);
        }
        MvcResult result = mockMvc.perform(request)
                .andExpect(status().isOk())
                .andReturn();
        return json(result);
    }

    private JsonNode field(String token, String petId, String nodeId, String name) throws Exception
    {
        MvcResult result = mockMvc.perform(get("/api/v1/pets/" + petId + "/timeline/nodes/" + nodeId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        return json(result).path("data").path(name);
    }

    private String createCareRecord(String token, String petId) throws Exception
    {
        mockMvc.perform(post("/api/v1/pets/" + petId + "/care-records")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"type":"vaccine","title":"狂犬疫苗","productName":"某品牌",
                                 "happenedAt":"2026-10-01","nextDueAt":"2027-10-01"}
                                """))
                .andExpect(status().isOk());
        JsonNode events = timeline(token, petId).path("data").path("events");
        for (JsonNode event : events)
        {
            if ("care".equals(event.path("origin").asText()))
            {
                return event.path("id").asText();
            }
        }
        throw new AssertionError("健康记录未同步出时间线投影");
    }

    private void bindMember(String ownerToken, String petId, long memberId) throws Exception
    {
        mockMvc.perform(post("/api/v1/pets/" + petId + "/members")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":\"" + memberId + "\"}"))
                .andExpect(status().isCreated());
    }

    private String createPet(String token) throws Exception
    {
        String avatarFileId = uploadImage(token);
        MvcResult created = mockMvc.perform(post("/api/v1/pets")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"时光豆包","categoryId":"dog-4","gender":"male",
                                 "birthday":"2023-05-16","homeDate":"2023-07-02","neutered":true,
                                 "personality":["粘人"],"intro":"错位时空测试",
                                 "avatarFileId":"%s","photos":[{"fileId":"%s"}],"sortOrder":0}
                                """.formatted(avatarFileId, avatarFileId)))
                .andExpect(status().isOk())
                .andReturn();
        return json(created).path("data").path("pet").path("id").asText();
    }

    private Long createUser()
    {
        PmUser user = new PmUser();
        user.setAppId("wx-test");
        user.setOpenid("pets-spacetime-" + UUID.randomUUID());
        user.setStatus(0);
        user.setCreatedAt(LocalDateTime.now());
        user.setUpdatedAt(LocalDateTime.now());
        userMapper.insert(user);
        jdbcTemplate.update("""
                INSERT INTO pm_user_profile (user_id, public_user_no, nickname, avatar_url, bio,
                    gender, is_gender_visible, post_count, like_count, created_vote_count,
                    pet_count, follower_count, following_count, created_at, updated_at)
                VALUES (?, ?, ?, '', '', 0, 0, 0, 0, 0, 0, 0, 0, NOW(3), NOW(3))
                """, user.getId(), "PS" + user.getId(), "时空用户" + user.getId());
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
        MockMultipartFile file = new MockMultipartFile(
                "file", "photo.png", "image/png", pngBytes());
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
            graphics.setColor(new Color(0x6FA8DC));
            graphics.fillRect(0, 0, 64, 64);
        }
        finally
        {
            graphics.dispose();
        }
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        ImageIO.write(image, "png", output);
        return output.toByteArray();
    }

    private JsonNode json(MvcResult result) throws Exception
    {
        return objectMapper.readTree(result.getResponse().getContentAsString(StandardCharsets.UTF_8));
    }
}
