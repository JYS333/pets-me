package com.ruoyi.front;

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
import org.assertj.core.api.Assertions;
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
 * 契约缺口补齐后的端到端验证（BACKEND_API_CONTRACT_DEVELOPMENT §8.1）：
 *
 * <ul>
 *   <li>发帖多宠关联：`petIds` / `petCategoryL1Ids` 入参，`petIds` / `linkedPets` 出参，分类筛选覆盖全部关联宠物；</li>
 *   <li>我参与的投票：`GET /community/votes/participated` 按本人选票时间倒序；</li>
 *   <li>时间线照片引用：`photoFiles` 提供稳定 `fileId`，编辑保存不会丢照片。</li>
 * </ul>
 *
 * <p>依赖已执行全部 sql 脚本（含 `post_pets`）的本地 MySQL 与本地 Redis。</p>
 */
@SpringBootTest(properties = {
        "pets.audit.auto-approve=true",
        "pets.media.local-root=target/test-media",
        "pets.media.public-base-url=http://127.0.0.1:8081"
})
@AutoConfigureMockMvc
class CommunityGapIntegrationTest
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
                    "DELETE FROM post_pets WHERE post_id IN (SELECT id FROM posts WHERE user_id = ?)", userId);
            jdbcTemplate.update(
                    "DELETE FROM post_images WHERE post_id IN (SELECT id FROM posts WHERE user_id = ?)", userId);
            jdbcTemplate.update("DELETE FROM vote_ballots WHERE user_id = ?", userId);
            jdbcTemplate.update("DELETE FROM vote_options WHERE vote_id IN ("
                    + "SELECT id FROM votes WHERE post_id IN (SELECT id FROM posts WHERE user_id = ?))", userId);
            jdbcTemplate.update("DELETE FROM votes WHERE post_id IN (SELECT id FROM posts WHERE user_id = ?)",
                    userId);
            jdbcTemplate.update("DELETE FROM audit_tasks WHERE target_type = 'post'"
                    + " AND target_id IN (SELECT id FROM posts WHERE user_id = ?)", userId);
            jdbcTemplate.update("DELETE FROM posts WHERE user_id = ?", userId);
            jdbcTemplate.update("DELETE FROM pet_timeline_photos WHERE timeline_event_id IN ("
                    + "SELECT id FROM pet_timeline_events WHERE pet_id IN ("
                    + "SELECT id FROM pets WHERE admin_user_id = ?))", userId);
            jdbcTemplate.update("DELETE FROM pet_timeline_events WHERE pet_id IN ("
                    + "SELECT id FROM pets WHERE admin_user_id = ?)", userId);
            jdbcTemplate.update("DELETE FROM pet_care_member_logs WHERE pet_id IN ("
                    + "SELECT id FROM pets WHERE admin_user_id = ?)", userId);
            jdbcTemplate.update("DELETE FROM pet_care_members WHERE pet_id IN ("
                    + "SELECT id FROM pets WHERE admin_user_id = ?)", userId);
            jdbcTemplate.update("DELETE FROM pet_photos WHERE pet_id IN ("
                    + "SELECT id FROM pets WHERE admin_user_id = ?)", userId);
            jdbcTemplate.update("DELETE FROM pet_photo_walls WHERE pet_id IN ("
                    + "SELECT id FROM pets WHERE admin_user_id = ?)", userId);
            jdbcTemplate.update("DELETE FROM pets WHERE admin_user_id = ?", userId);
            jdbcTemplate.update("DELETE FROM pm_user_profile WHERE user_id = ?", userId);
            jdbcTemplate.update("DELETE FROM pm_user WHERE id = ?", userId);
        }
        createdUserIds.clear();
    }

    @Test
    @DisplayName("发帖关联最多 3 只宠物：入参 petIds，出参 petIds + linkedPets，分类筛选覆盖任一宠物")
    void createPostLinksMultiplePets() throws Exception
    {
        long userId = createUser();
        String token = issueToken(userId);
        String fileId = uploadImage(token);
        long catPet = createPet(token, "橘子", "cat-1", 0);
        long dogPet = createPet(token, "豆包", "dog-4", 1);
        long rabbitPet = createPet(token, "团子", "rabbit-1", 2);

        MvcResult created = mockMvc.perform(post("/api/v1/community/posts")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"content":"三只一起晒太阳","images":[{"fileId":"%s"}],"tags":[],
                                 "petIds":["%d","%d","%d"],"petCategoryL1Ids":["cat","dog","rabbit"]}
                                """.formatted(fileId, catPet, dogPet, rabbitPet)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.petIds.length()", org.hamcrest.Matchers.is(3)))
                .andExpect(jsonPath("$.data.linkedPets.length()", org.hamcrest.Matchers.is(3)))
                .andExpect(jsonPath("$.data.linkedPets[0].id", org.hamcrest.Matchers.is(String.valueOf(catPet))))
                .andExpect(jsonPath("$.data.petId", org.hamcrest.Matchers.is(String.valueOf(catPet))))
                .andReturn();
        String postId = json(created).path("data").path("id").asText();

        // post_pets 落库：3 行，sort_order 0..2
        Assertions.assertThat(jdbcTemplate.queryForList(
                "SELECT pet_id FROM post_pets WHERE post_id = ? ORDER BY sort_order", Long.class, postId))
                .containsExactly(catPet, dogPet, rabbitPet);

        // 详情也返回数组（单条场景走另一条装配路径）
        mockMvc.perform(get("/api/v1/community/posts/" + postId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.linkedPets.length()", org.hamcrest.Matchers.is(3)));

        // 分类筛选：副关联宠物的分类也能命中
        mockMvc.perform(get("/api/v1/community/feed").param("category", "rabbit"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.list[?(@.id=='" + postId + "')]",
                        org.hamcrest.Matchers.hasSize(1)));
    }

    @Test
    @DisplayName("多宠关联参数校验：超过 3 只、分类数组与宠物数组不等长都拒绝")
    void createPostRejectsInvalidPetLinks() throws Exception
    {
        long userId = createUser();
        String token = issueToken(userId);
        String fileId = uploadImage(token);
        long pet = createPet(token, "单人宠", "cat-1", 0);

        mockMvc.perform(post("/api/v1/community/posts")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"content":"超限","images":[{"fileId":"%s"}],
                                 "petIds":["%d","%d","%d","%d"]}
                                """.formatted(fileId, pet, pet, pet, pet)))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/v1/community/posts")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"content":"分类不匹配","images":[{"fileId":"%s"}],
                                 "petIds":["%d"],"petCategoryL1Ids":["cat","dog"]}
                                """.formatted(fileId, pet)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("我参与的投票：按参与时间倒序，只含本人投过票的已发布投票")
    void listParticipatedVotes() throws Exception
    {
        long authorId = createUser();
        long voterId = createUser();
        String authorToken = issueToken(authorId);
        String voterToken = issueToken(voterId);

        String firstVoteId = createVote(authorToken, "先投这个");
        String secondVoteId = createVote(authorToken, "后投这个");
        participate(voterToken, firstVoteId, "第一个选项");
        Thread.sleep(5L);
        participate(voterToken, secondVoteId, "第一个选项");

        // 作者只是发起、没参与，不应出现在参与列表里
        mockMvc.perform(get("/api/v1/community/votes/participated")
                        .header("Authorization", "Bearer " + authorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total", org.hamcrest.Matchers.is(0)));

        mockMvc.perform(get("/api/v1/community/votes/participated")
                        .header("Authorization", "Bearer " + voterToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total", org.hamcrest.Matchers.is(2)))
                .andExpect(jsonPath("$.data.list[0].id", org.hamcrest.Matchers.is(secondVoteId)))
                .andExpect(jsonPath("$.data.list[1].id", org.hamcrest.Matchers.is(firstVoteId)));

        // 分页参数可用
        mockMvc.perform(get("/api/v1/community/votes/participated")
                        .header("Authorization", "Bearer " + voterToken)
                        .param("page", "1")
                        .param("pageSize", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.list.length()", org.hamcrest.Matchers.is(1)))
                .andExpect(jsonPath("$.data.hasMore", org.hamcrest.Matchers.is(true)));
    }

    @Test
    @DisplayName("我参与的投票需要登录")
    void participatedVotesRequireLogin() throws Exception
    {
        mockMvc.perform(get("/api/v1/community/votes/participated"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("时间线节点返回 photoFiles，编辑保存时照片不丢")
    void timelineReturnsPhotoFilesForEditing() throws Exception
    {
        long userId = createUser();
        String token = issueToken(userId);
        long petId = createPet(token, "照片宠", "cat-1", 0);
        String firstFile = uploadImage(token);
        String secondFile = uploadImage(token);

        MvcResult created = mockMvc.perform(post("/api/v1/pets/" + petId + "/timeline/nodes")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"第一次剪毛","body":"很配合","photos":[{"fileId":"%s"},{"fileId":"%s"}],
                                 "occurredAt":"2026-11-01T10:00:00","visibility":"public"}
                                """.formatted(firstFile, secondFile)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.photos.length()", org.hamcrest.Matchers.is(2)))
                .andExpect(jsonPath("$.data.photoFiles.length()", org.hamcrest.Matchers.is(2)))
                .andExpect(jsonPath("$.data.photoFiles[0].fileId", org.hamcrest.Matchers.is(firstFile)))
                .andExpect(jsonPath("$.data.photoFiles[1].fileId", org.hamcrest.Matchers.is(secondFile)))
                .andReturn();
        String eventId = json(created).path("data").path("id").asText();

        // 前端编辑：只改标题，照片用 photoFiles 的 fileId 原样回填
        mockMvc.perform(patch("/api/v1/pets/" + petId + "/timeline/nodes/" + eventId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"第一次剪毛（改）","body":"很配合",
                                 "photos":[{"fileId":"%s"},{"fileId":"%s"}],
                                 "occurredAt":"2026-11-01T10:00:00","visibility":"public"}
                                """.formatted(firstFile, secondFile)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.photoFiles.length()", org.hamcrest.Matchers.is(2)))
                .andExpect(jsonPath("$.data.photoFiles[1].fileId", org.hamcrest.Matchers.is(secondFile)));
    }

    // ------------------------------------------------------------------ 辅助

    private long createPet(String token, String name, String categoryId, int sortOrder) throws Exception
    {
        String fileId = uploadImage(token);
        MvcResult result = mockMvc.perform(post("/api/v1/pets")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"%s","categoryId":"%s","gender":"unknown","personality":["安静"],
                                 "avatarFileId":"%s","photos":[{"fileId":"%s"}],"sortOrder":%d}
                                """.formatted(name, categoryId, fileId, fileId, sortOrder)))
                .andExpect(status().isOk())
                .andReturn();
        return json(result).path("data").path("pet").path("id").asLong();
    }

    private String createVote(String token, String question) throws Exception
    {
        MvcResult result = mockMvc.perform(post("/api/v1/community/votes")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"question":"%s","options":[{"text":"第一个选项"},{"text":"第二个选项"}],
                                 "durationHours":24}
                                """.formatted(question)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.vote.options.length()", org.hamcrest.Matchers.is(2)))
                .andReturn();
        return json(result).path("data").path("id").asText();
    }

    private void participate(String token, String voteId, String optionText) throws Exception
    {
        MvcResult detail = mockMvc.perform(get("/api/v1/community/votes/" + voteId))
                .andExpect(status().isOk())
                .andReturn();
        String optionId = "";
        for (JsonNode option : json(detail).path("data").path("vote").path("options"))
        {
            if (optionText.equals(option.path("text").asText()))
            {
                optionId = option.path("id").asText();
            }
        }
        Assertions.assertThat(optionId).isNotEmpty();

        mockMvc.perform(post("/api/v1/community/votes/" + voteId + "/participate")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"optionId\":\"" + optionId + "\",\"reason\":\"\"}"))
                .andExpect(status().isOk());
    }

    private Long createUser()
    {
        PmUser user = new PmUser();
        user.setAppId("wx-test");
        user.setOpenid("gap-" + UUID.randomUUID());
        user.setStatus(0);
        user.setCreatedAt(LocalDateTime.now());
        user.setUpdatedAt(LocalDateTime.now());
        userMapper.insert(user);
        jdbcTemplate.update("""
                INSERT INTO pm_user_profile (user_id, public_user_no, nickname, avatar_url, bio,
                    gender, is_gender_visible, post_count, like_count, created_vote_count,
                    pet_count, follower_count, following_count, created_at, updated_at)
                VALUES (?, ?, ?, '', '', 0, 0, 0, 0, 0, 0, 0, 0, NOW(3), NOW(3))
                """, user.getId(), "PG" + user.getId(), "缺口测试" + user.getId());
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
            graphics.setColor(new Color(0x7BA05B));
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
