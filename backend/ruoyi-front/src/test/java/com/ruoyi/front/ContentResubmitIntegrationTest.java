package com.ruoyi.front;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ruoyi.front.domain.entity.PmUser;
import com.ruoyi.front.mapper.PmUserMapper;
import com.ruoyi.front.security.FrontLoginUser;
import com.ruoyi.front.security.IMiniProgramTokenService;
import com.ruoyi.pets.service.audit.ModerationService;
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
 * 内容驳回后的修改重提闭环（2026-11-20-pets-me-content-review-api §3.2 / §3.3）。
 *
 * <p>覆盖：作者读取驳回原因、公开接口不可见、同 ID 重提回到 pending、重提重复请求 409、
 * 审核结果站内信使用 `post_review` / `vote_review` 目标类型。</p>
 */
@SpringBootTest(properties = {
        "pets.audit.auto-approve=false",
        "pets.media.local-root=target/test-media",
        "pets.media.public-base-url=http://127.0.0.1:8081"
})
@AutoConfigureMockMvc
class ContentResubmitIntegrationTest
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
    private ModerationService moderationService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final List<Long> createdUserIds = new ArrayList<>();

    @AfterEach
    void cleanUp()
    {
        for (Long userId : createdUserIds)
        {
            jdbcTemplate.update("DELETE FROM post_images WHERE post_id IN ("
                    + "SELECT id FROM posts WHERE user_id = ?)", userId);
            jdbcTemplate.update("DELETE FROM post_pets WHERE post_id IN ("
                    + "SELECT id FROM posts WHERE user_id = ?)", userId);
            jdbcTemplate.update("DELETE FROM audit_tasks WHERE target_type = 'post' AND target_id IN ("
                    + "SELECT id FROM posts WHERE user_id = ?)", userId);
            jdbcTemplate.update("DELETE FROM audit_tasks WHERE target_type = 'vote' AND target_id IN ("
                    + "SELECT id FROM votes WHERE post_id IN (SELECT id FROM posts WHERE user_id = ?))", userId);
            jdbcTemplate.update("DELETE FROM audit_tasks WHERE target_type = 'image' AND parent_audit_id IS NULL"
                    + " AND created_by = ?", userId);
            jdbcTemplate.update("DELETE FROM messages WHERE user_id = ?", userId);
            jdbcTemplate.update("DELETE FROM vote_options WHERE vote_id IN ("
                    + "SELECT id FROM votes WHERE post_id IN (SELECT id FROM posts WHERE user_id = ?))", userId);
            jdbcTemplate.update("DELETE FROM votes WHERE post_id IN (SELECT id FROM posts WHERE user_id = ?)", userId);
            jdbcTemplate.update("DELETE FROM posts WHERE user_id = ?", userId);
            jdbcTemplate.update("DELETE FROM pm_user_profile WHERE user_id = ?", userId);
            jdbcTemplate.update("DELETE FROM pm_user WHERE id = ?", userId);
        }
        createdUserIds.clear();
    }

    @Test
    @DisplayName("帖子：作者读得到驳回原因，公开 Feed 不可见，同 ID 重提回到 pending 并新建审核任务")
    void rejectedPostCanBeResubmittedInPlace() throws Exception
    {
        long userId = createUser();
        String token = issueToken(userId);
        String fileId = uploadImage(token);

        String postId = createPost(token, fileId, "初版内容");
        jdbcTemplate.update("UPDATE posts SET review_status = 'pending' WHERE id = ?", Long.valueOf(postId));

        rejectLatest("post", Long.parseLong(postId), "图片包含敏感信息");

        // 作者：能读到驳回状态、原因与审核时间
        mockMvc.perform(get("/api/v1/community/posts/" + postId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.reviewStatus", org.hamcrest.Matchers.is("rejected")))
                .andExpect(jsonPath("$.data.reviewRejectionReason",
                        org.hamcrest.Matchers.is("图片包含敏感信息")))
                .andExpect(jsonPath("$.data.reviewedAt", org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.isEmptyOrNullString())));

        // 公开侧：匿名不可见，Feed 不返回
        mockMvc.perform(get("/api/v1/community/feed"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.list[?(@.id=='" + postId + "')]",
                        org.hamcrest.Matchers.hasSize(0)));

        // 审核结果站内信：post_review 目标类型
        Integer messages = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM messages WHERE user_id = ? AND target_type = 'post_review'",
                Integer.class, userId);
        org.assertj.core.api.Assertions.assertThat(messages).isGreaterThanOrEqualTo(1);

        // 重提：同 ID、换正文与图片、回到 pending
        String newFileId = uploadImage(token);
        mockMvc.perform(put("/api/v1/community/posts/" + postId + "/resubmit")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"content":"改过的内容","images":[{"fileId":"%s"}],"tags":[]}
                                """.formatted(newFileId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id", org.hamcrest.Matchers.is(postId)))
                .andExpect(jsonPath("$.data.content", org.hamcrest.Matchers.is("改过的内容")))
                .andExpect(jsonPath("$.data.reviewStatus", org.hamcrest.Matchers.is("pending")));

        // 审核任务按轮次累加，旧任务保留
        Integer tasks = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM audit_tasks WHERE target_type = 'post' AND target_id = ?",
                Integer.class, Long.parseLong(postId));
        org.assertj.core.api.Assertions.assertThat(tasks).isEqualTo(2);

        // 重提后仍不在公开 Feed
        mockMvc.perform(get("/api/v1/community/feed"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.list[?(@.id=='" + postId + "')]",
                        org.hamcrest.Matchers.hasSize(0)));

        // pending 状态不允许再次重提
        mockMvc.perform(put("/api/v1/community/posts/" + postId + "/resubmit")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"content":"再次重提","images":[{"fileId":"%s"}],"tags":[]}
                                """.formatted(newFileId)))
                .andExpect(status().isConflict());
    }

    @Test
    @DisplayName("投票：驳回后同 ID 重提，重置选项与截止时间并回到 pending")
    void rejectedVoteCanBeResubmittedInPlace() throws Exception
    {
        long userId = createUser();
        String token = issueToken(userId);

        MvcResult created = mockMvc.perform(post("/api/v1/community/votes")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"question":"要不要买这个","options":[{"text":"要"},{"text":"不要"}],
                                 "durationHours":24}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.reviewStatus", org.hamcrest.Matchers.is("pending")))
                .andReturn();
        String voteId = json(created).path("data").path("id").asText();

        rejectLatest("vote", Long.parseLong(voteId), "问题包含营销文案");

        mockMvc.perform(get("/api/v1/community/votes/" + voteId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.reviewStatus", org.hamcrest.Matchers.is("rejected")))
                .andExpect(jsonPath("$.data.reviewRejectionReason", org.hamcrest.Matchers.is("问题包含营销文案")));

        mockMvc.perform(put("/api/v1/community/votes/" + voteId + "/resubmit")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"question":"要不要一起散步","options":[{"text":"要"},{"text":"不了"}],
                                 "durationHours":48}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id", org.hamcrest.Matchers.is(voteId)))
                .andExpect(jsonPath("$.data.reviewStatus", org.hamcrest.Matchers.is("pending")))
                .andExpect(jsonPath("$.data.vote.question", org.hamcrest.Matchers.is("要不要一起散步")));

        Integer messages = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM messages WHERE user_id = ? AND target_type = 'vote_review'",
                Integer.class, userId);
        org.assertj.core.api.Assertions.assertThat(messages).isGreaterThanOrEqualTo(1);

        Integer openOptions = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM vote_options WHERE vote_id = ?", Integer.class, Long.parseLong(voteId));
        org.assertj.core.api.Assertions.assertThat(openOptions).isEqualTo(2);
    }

    @Test
    @DisplayName("重提接口要求登录，且只有作者本人可重提")
    void resubmitRequiresAuthor() throws Exception
    {
        long authorId = createUser();
        long otherId = createUser();
        String authorToken = issueToken(authorId);
        String otherToken = issueToken(otherId);
        String fileId = uploadImage(authorToken);
        String postId = createPost(authorToken, fileId, "别人的帖子");
        jdbcTemplate.update("UPDATE posts SET review_status = 'pending' WHERE id = ?", Long.valueOf(postId));
        rejectLatest("post", Long.parseLong(postId), "违规");

        mockMvc.perform(put("/api/v1/community/posts/" + postId + "/resubmit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"content":"冒名重提","images":[{"fileId":"%s"}],"tags":[]}
                                """.formatted(fileId)))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(put("/api/v1/community/posts/" + postId + "/resubmit")
                        .header("Authorization", "Bearer " + otherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"content":"冒名重提","images":[{"fileId":"%s"}],"tags":[]}
                                """.formatted(fileId)))
                .andExpect(status().isForbidden());
    }

    // ------------------------------------------------------------------ 辅助

    private void rejectLatest(String targetType, long targetId, String reason)
    {
        Long auditId = jdbcTemplate.queryForObject(
                "SELECT id FROM audit_tasks WHERE target_type = ? AND target_id = ? ORDER BY id DESC LIMIT 1",
                Long.class, targetType, targetId);
        moderationService.review(auditId, 1L, false, reason);
    }

    private String createPost(String token, String fileId, String content) throws Exception
    {
        MvcResult result = mockMvc.perform(post("/api/v1/community/posts")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"content":"%s","images":[{"fileId":"%s"}],"tags":[]}
                                """.formatted(content, fileId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.reviewStatus", org.hamcrest.Matchers.is("pending")))
                .andReturn();
        return json(result).path("data").path("id").asText();
    }

    private Long createUser()
    {
        PmUser user = new PmUser();
        user.setAppId("wx-test");
        user.setOpenid("resubmit-" + UUID.randomUUID());
        user.setStatus(0);
        user.setCreatedAt(LocalDateTime.now());
        user.setUpdatedAt(LocalDateTime.now());
        userMapper.insert(user);
        jdbcTemplate.update("""
                INSERT INTO pm_user_profile (user_id, public_user_no, nickname, avatar_url, bio,
                    gender, is_gender_visible, post_count, like_count, created_vote_count,
                    pet_count, follower_count, following_count, created_at, updated_at)
                VALUES (?, ?, ?, '', '', 0, 0, 0, 0, 0, 0, 0, 0, NOW(3), NOW(3))
                """, user.getId(), "PR" + user.getId(), "重提测试" + user.getId());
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
