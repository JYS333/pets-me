package com.ruoyi.front;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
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
import com.ruoyi.pets.mapper.PmUserProfileMapper;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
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
 * schema v3.0 端到端流程：认证、分类、宠物与共同养护、时间线、社区、投票、榜单、消息与 MBTI。
 *
 * <p>依赖已执行全部 sql 脚本的本地 MySQL（默认库 pets_me）与本地 Redis。</p>
 */
@SpringBootTest(properties = {
        "pets.audit.auto-approve=true",
        "pets.media.local-root=target/test-media",
        "pets.media.public-base-url=http://127.0.0.1:8081"
})
@AutoConfigureMockMvc
class CommunityFlowIntegrationTest
{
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
            jdbcTemplate.update("DELETE FROM pet_mbti_results WHERE user_id = ?", userId);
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
                    DELETE FROM pet_likes WHERE pet_id IN (
                        SELECT id FROM pets WHERE admin_user_id = ?)""", userId);
            jdbcTemplate.update("""
                    DELETE FROM pet_weekly_stats WHERE pet_id IN (
                        SELECT id FROM pets WHERE admin_user_id = ?)""", userId);
            jdbcTemplate.update("""
                    DELETE FROM pet_avatar_configs WHERE pet_id IN (
                        SELECT id FROM pets WHERE admin_user_id = ?)""", userId);
            jdbcTemplate.update("DELETE FROM pets WHERE admin_user_id = ?", userId);

            jdbcTemplate.update("""
                    DELETE FROM vote_ballots WHERE vote_id IN (
                        SELECT id FROM votes WHERE post_id IN (
                            SELECT id FROM posts WHERE user_id = ?))""", userId);
            jdbcTemplate.update("""
                    DELETE FROM vote_options WHERE vote_id IN (
                        SELECT id FROM votes WHERE post_id IN (
                            SELECT id FROM posts WHERE user_id = ?))""", userId);
            jdbcTemplate.update("""
                    DELETE FROM vote_images WHERE vote_id IN (
                        SELECT id FROM votes WHERE post_id IN (
                            SELECT id FROM posts WHERE user_id = ?))""", userId);
            jdbcTemplate.update("""
                    DELETE FROM votes WHERE post_id IN (
                        SELECT id FROM posts WHERE user_id = ?)""", userId);
            jdbcTemplate.update("""
                    DELETE FROM post_images WHERE post_id IN (
                        SELECT id FROM posts WHERE user_id = ?)""", userId);
            jdbcTemplate.update("DELETE FROM post_likes WHERE user_id = ?", userId);
            jdbcTemplate.update("DELETE FROM feed_dismissals WHERE user_id = ?", userId);
            jdbcTemplate.update("DELETE FROM reports WHERE reporter_id = ?", userId);
            jdbcTemplate.update("""
                    DELETE FROM audit_tasks WHERE target_id IN (
                        SELECT id FROM posts WHERE user_id = ?)""", userId);
            jdbcTemplate.update("DELETE FROM posts WHERE user_id = ?", userId);
            jdbcTemplate.update("DELETE FROM messages WHERE user_id = ?", userId);
            jdbcTemplate.update("DELETE FROM pm_user_follow WHERE follower_id = ? "
                    + "OR followee_id = ?", userId, userId);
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
    void fullCommunityFlow() throws Exception
    {
        long ownerId = createUser();
        long friendId = createUser();
        String ownerToken = issueToken(ownerId);
        String friendToken = issueToken(friendId);

        // 匿名可读分类树，停用项一起下发
        mockMvc.perform(get("/api/v1/pet-categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()", org.hamcrest.Matchers.is(10)))
                .andExpect(jsonPath("$.data[0].children[1].aliases[0]",
                        org.hamcrest.Matchers.is("大橘")));

        // 未登录访问受保护接口
        mockMvc.perform(get("/api/v1/pets"))
                .andExpect(status().isUnauthorized());

        // 上传两张图片
        String coverFileId = uploadImage(ownerToken);
        String secondFileId = uploadImage(ownerToken);

        // 创建宠物
        MvcResult created = mockMvc.perform(post("/api/v1/pets")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "豆包",
                                  "categoryId": "dog-4",
                                  "gender": "male",
                                  "birthday": "2023-05-16",
                                  "homeDate": "2023-07-02",
                                  "neutered": true,
                                  "personality": ["粘人", "活泼"],
                                  "intro": "最会撒娇的柯基",
                                  "avatarFileId": "%s",
                                  "photos": [{"fileId": "%s"}, {"fileId": "%s"}],
                                  "sortOrder": 0,
                                  "wall": {"layoutId": "4-a", "mode": "multi",
                                           "photoIds": ["%s", "%s", "%s", "%s"], "gap": 3}
                                }
                                """.formatted(coverFileId, coverFileId, secondFileId,
                                coverFileId, secondFileId, coverFileId, secondFileId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code", org.hamcrest.Matchers.is(0)))
                .andExpect(jsonPath("$.data.pet.name", org.hamcrest.Matchers.is("豆包")))
                .andExpect(jsonPath("$.data.pet.category.name", org.hamcrest.Matchers.is("柯基犬")))
                .andExpect(jsonPath("$.data.pet.viewerRole", org.hamcrest.Matchers.is("admin")))
                .andExpect(jsonPath("$.data.pet.photos.length()", org.hamcrest.Matchers.is(2)))
                .andExpect(jsonPath("$.data.wall.mode", org.hamcrest.Matchers.is("multi")))
                .andReturn();
        String petId = json(created).path("data").path("pet").path("id").asText();

        // 访客读详情：权限为 visitor，无编辑能力
        mockMvc.perform(get("/api/v1/pets/" + petId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.pet.viewerRole", org.hamcrest.Matchers.is("visitor")))
                .andExpect(jsonPath("$.data.pet.permissions.canEditPet",
                        org.hamcrest.Matchers.is(false)));

        // 用户搜索 + 绑定共同养护成员
        mockMvc.perform(get("/api/v1/users/search")
                        .param("keyword", "")
                        .param("petId", petId)
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk());

        MvcResult bound = mockMvc.perform(post("/api/v1/pets/" + petId + "/members")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":\"" + friendId + "\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.created", org.hamcrest.Matchers.is(true)))
                .andExpect(jsonPath("$.data.memberCount", org.hamcrest.Matchers.is(1)))
                .andReturn();
        assertThat(json(bound).path("data").path("membershipId").asText()).isNotBlank();

        // 重复绑定幂等
        mockMvc.perform(post("/api/v1/pets/" + petId + "/members")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":\"" + friendId + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.created", org.hamcrest.Matchers.is(false)));

        // 成员可查看共同养护信息并写时间线
        mockMvc.perform(get("/api/v1/pets/" + petId + "/co-care")
                        .header("Authorization", "Bearer " + friendToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.viewerRole", org.hamcrest.Matchers.is("member")))
                .andExpect(jsonPath("$.data.availableSlots", org.hamcrest.Matchers.is(0)));

        mockMvc.perform(post("/api/v1/pets/" + petId + "/timeline/nodes")
                        .header("Authorization", "Bearer " + friendToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"第一次一起散步","body":"走了两公里","photos":[],
                                 "occurredAt":"2026-11-01T10:00:00","visibility":"public"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.origin", org.hamcrest.Matchers.is("manual")))
                .andExpect(jsonPath("$.data.permissions.canEdit", org.hamcrest.Matchers.is(true)));

        // 成员不能改档案
        mockMvc.perform(patch("/api/v1/pets/" + petId)
                        .header("Authorization", "Bearer " + friendToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"改名\"}"))
                .andExpect(status().isForbidden());

        // 健康记录写入并同步时间线
        MvcResult care = mockMvc.perform(post("/api/v1/pets/" + petId + "/care-records")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"type":"vaccine","title":"狂犬疫苗","productName":"某品牌",
                                 "happenedAt":"2026-10-01","nextDueAt":"2027-10-01"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.type", org.hamcrest.Matchers.is("vaccine")))
                .andReturn();
        assertThat(json(care).path("data").path("id").asText()).isNotBlank();

        // 扩展类型洗护可写入，并同步为对应 careType 的时间线投影
        mockMvc.perform(post("/api/v1/pets/" + petId + "/care-records")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"type":"grooming","title":"上门洗护","productName":"低敏沐浴露",
                                 "happenedAt":"2026-10-08","nextDueAt":""}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.type", org.hamcrest.Matchers.is("grooming")));
        MvcResult groomingTimeline = mockMvc.perform(get("/api/v1/pets/" + petId + "/timeline")
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andReturn();
        assertThat(json(groomingTimeline).path("data").path("events").findValuesAsText("careType"))
                .contains("grooming");

        // 时间线：公开开关默认关闭，访客看不到节点
        mockMvc.perform(get("/api/v1/pets/" + petId + "/timeline"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.timelinePublic", org.hamcrest.Matchers.is(false)))
                .andExpect(jsonPath("$.data.events.length()", org.hamcrest.Matchers.is(0)));

        mockMvc.perform(patch("/api/v1/pets/" + petId + "/timeline/settings")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"timelinePublic\":true}"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/pets/" + petId + "/timeline"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.events.length()", org.hamcrest.Matchers.is(1)))
                .andExpect(jsonPath("$.data.events[0].title",
                        org.hamcrest.Matchers.is("第一次一起散步")));

        // 发布帖子
        String postCover = uploadImage(ownerToken);
        MvcResult postResult = mockMvc.perform(post("/api/v1/community/posts")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"content":"今天第一次学会在电梯里安静坐好",
                                 "images":[{"fileId":"%s"}],
                                 "tags":["日常"],"petId":"%s"}
                                """.formatted(postCover, petId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.reviewStatus",
                        org.hamcrest.Matchers.is("published")))
                .andExpect(jsonPath("$.data.images.length()", org.hamcrest.Matchers.is(1)))
                .andReturn();
        String postId = json(postResult).path("data").path("id").asText();
        mockMvc.perform(get("/api/v1/users/me")
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.stats.postCount", org.hamcrest.Matchers.is(1)))
                .andExpect(jsonPath("$.data.stats.likeCount", org.hamcrest.Matchers.is(0)))
                .andExpect(jsonPath("$.data.stats.createdVoteCount", org.hamcrest.Matchers.is(0)))
                .andExpect(jsonPath("$.data.stats.participatedVoteCount", org.hamcrest.Matchers.is(0)))
                .andExpect(jsonPath("$.data.stats.petLikeCount", org.hamcrest.Matchers.is(0)));

        // Feed 与详情
        mockMvc.perform(get("/api/v1/community/feed").param("contentType", "post"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.list[0].id", org.hamcrest.Matchers.is(postId)));
        mockMvc.perform(get("/api/v1/community/posts/" + postId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.linkedPet.name", org.hamcrest.Matchers.is("豆包")));

        // 点赞与取消
        mockMvc.perform(post("/api/v1/community/posts/" + postId + "/like")
                        .header("Authorization", "Bearer " + friendToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.isLiked", org.hamcrest.Matchers.is(true)))
                .andExpect(jsonPath("$.data.likeCount", org.hamcrest.Matchers.is(1)));
        mockMvc.perform(get("/api/v1/users/me")
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.stats.likeCount", org.hamcrest.Matchers.is(1)));
        mockMvc.perform(delete("/api/v1/community/posts/" + postId + "/like")
                        .header("Authorization", "Bearer " + friendToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.likeCount", org.hamcrest.Matchers.is(0)));
        mockMvc.perform(get("/api/v1/users/me")
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.stats.likeCount", org.hamcrest.Matchers.is(0)));

        // 发起投票并参与
        MvcResult voteResult = mockMvc.perform(post("/api/v1/community/votes")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"question":"它更爱吃哪种零食？","durationHours":24,
                                 "options":[{"text":"冻干"},{"text":"肉干"}],
                                 "petId":"%s"}
                                """.formatted(petId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.vote.options.length()", org.hamcrest.Matchers.is(2)))
                .andReturn();
        String voteId = json(voteResult).path("data").path("id").asText();
        String optionId = json(voteResult).path("data").path("vote").path("options")
                .path(0).path("id").asText();
        mockMvc.perform(get("/api/v1/users/me")
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.stats.postCount", org.hamcrest.Matchers.is(1)))
                .andExpect(jsonPath("$.data.stats.createdVoteCount", org.hamcrest.Matchers.is(1)));

        mockMvc.perform(post("/api/v1/community/votes/" + voteId + "/participate")
                        .header("Authorization", "Bearer " + friendToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"optionId\":\"" + optionId + "\",\"reason\":\"冻干更香\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.hasVoted", org.hamcrest.Matchers.is(true)))
                .andExpect(jsonPath("$.data.totalVotes", org.hamcrest.Matchers.is(1)))
                .andExpect(jsonPath("$.data.reasonCount", org.hamcrest.Matchers.is(1)));
        mockMvc.perform(get("/api/v1/users/me")
                        .header("Authorization", "Bearer " + friendToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.stats.participatedVoteCount",
                        org.hamcrest.Matchers.is(1)));

        mockMvc.perform(get("/api/v1/community/votes/" + voteId + "/reasons"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.list[0].reason", org.hamcrest.Matchers.is("冻干更香")));

        mockMvc.perform(get("/api/v1/community/votes/mine")
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.list.length()", org.hamcrest.Matchers.is(1)));

        // 举报进入审核队列
        mockMvc.perform(post("/api/v1/community/reports")
                        .header("Authorization", "Bearer " + friendToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"targetType\":\"post\",\"targetId\":\"" + postId
                                + "\",\"reason\":\"spam\",\"detail\":\"测试举报\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status", org.hamcrest.Matchers.is("pending")));

        // 宠物点赞与人气
        mockMvc.perform(put("/api/v1/pets/" + petId + "/like")
                        .header("Authorization", "Bearer " + friendToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.isLiked", org.hamcrest.Matchers.is(true)))
                .andExpect(jsonPath("$.data.likeCount", org.hamcrest.Matchers.is(1)))
                .andExpect(jsonPath("$.data.weeklyLikeCount", org.hamcrest.Matchers.is(1)));
        mockMvc.perform(get("/api/v1/users/me")
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.stats.petLikeCount", org.hamcrest.Matchers.is(1)));

        mockMvc.perform(get("/api/v1/pets/" + petId + "/popularity"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.likeCount", org.hamcrest.Matchers.is(1)));

        // MBTI 题库与结果
        mockMvc.perform(get("/api/v1/mbti/questions").param("species", "dog")
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()", org.hamcrest.Matchers.is(36)));

        // 消息：点赞与投票通知已产生
        mockMvc.perform(get("/api/v1/messages").param("type", "interaction")
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].type", org.hamcrest.Matchers.is("interaction")));

        // 成员主动退出后权限失效
        mockMvc.perform(post("/api/v1/pets/" + petId + "/co-care/leave")
                        .header("Authorization", "Bearer " + friendToken))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/pets/" + petId + "/co-care")
                        .header("Authorization", "Bearer " + friendToken))
                .andExpect(status().isForbidden());

        // 删除宠物
        mockMvc.perform(delete("/api/v1/pets/" + petId)
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/pets/" + petId))
                .andExpect(status().isNotFound());
    }

    @Test
    void petLimitAndPrivateVisibility() throws Exception
    {
        long ownerId = createUser();
        String token = issueToken(ownerId);

        for (int index = 0; index < 3; index++)
        {
            String fileId = uploadImage(token);
            mockMvc.perform(post("/api/v1/pets")
                            .header("Authorization", "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"name":"宠物%s","categoryId":"cat-1","gender":"unknown",
                                     "personality":["安静"],"avatarFileId":"%s",
                                     "photos":[{"fileId":"%s"}],"sortOrder":%d}
                                    """.formatted(index, fileId, fileId, index)))
                    .andExpect(status().isOk());
        }

        String fileId = uploadImage(token);
        mockMvc.perform(post("/api/v1/pets")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"第四只","categoryId":"cat-1","gender":"unknown",
                                 "personality":["安静"],"avatarFileId":"%s",
                                 "photos":[{"fileId":"%s"}],"sortOrder":0}
                                """.formatted(fileId, fileId)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code", org.hamcrest.Matchers.is(4002)));

        MvcResult mine = mockMvc.perform(get("/api/v1/pets")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()", org.hamcrest.Matchers.is(3)))
                .andReturn();
        String firstPetId = json(mine).path("data").path(0).path("id").asText();

        mockMvc.perform(patch("/api/v1/pets/" + firstPetId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"visibility\":\"private\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.pet.id", org.hamcrest.Matchers.is(firstPetId)));

        // 私密宠物对访客按不存在处理
        mockMvc.perform(get("/api/v1/pets/" + firstPetId))
                .andExpect(status().isNotFound());
    }

    // ------------------------------------------------------------------ 辅助

    private Long createUser()
    {
        PmUser user = new PmUser();
        user.setAppId("wx-test");
        user.setOpenid("pets-" + UUID.randomUUID());
        user.setStatus(0);
        user.setCreatedAt(LocalDateTime.now());
        user.setUpdatedAt(LocalDateTime.now());
        userMapper.insert(user);
        jdbcTemplate.update("""
                INSERT INTO pm_user_profile (user_id, public_user_no, nickname, avatar_url, bio,
                    gender, is_gender_visible, post_count, like_count, created_vote_count,
                    pet_count, follower_count, following_count, created_at, updated_at)
                VALUES (?, ?, ?, '', '', 0, 0, 0, 0, 0, 0, 0, 0, NOW(3), NOW(3))
                """, user.getId(), "PB" + user.getId(), "测试用户" + user.getId());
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
                .andExpect(jsonPath("$.data.status", org.hamcrest.Matchers.is("temporary")))
                .andReturn();
        return json(result).path("data").path("fileId").asText();
    }

    private byte[] pngBytes() throws Exception
    {
        BufferedImage image = new BufferedImage(64, 64, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = image.createGraphics();
        try
        {
            graphics.setColor(new Color(0xE8A15C));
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

    private LocalDate today()
    {
        return LocalDate.now();
    }
}
