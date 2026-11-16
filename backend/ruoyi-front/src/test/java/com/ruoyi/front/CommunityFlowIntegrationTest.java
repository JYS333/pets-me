package com.ruoyi.front;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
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
import com.ruoyi.pets.mapper.PmUserProfileMapper;
import com.ruoyi.pets.service.profile.ProfileService;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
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
    private ProfileService profileService;

    @Autowired
    private IMiniProgramTokenService tokenService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private Long firstUserId;
    private Long secondUserId;

    @AfterEach
    void cleanUp()
    {
        if (firstUserId == null)
        {
            return;
        }
        String users = secondUserId == null
                ? firstUserId.toString()
                : firstUserId + "," + secondUserId;
        jdbcTemplate.update("DELETE FROM messages WHERE user_id IN (" + users + ")");
        jdbcTemplate.update("DELETE FROM reports WHERE reporter_id IN (" + users + ")");
        jdbcTemplate.update("""
                DELETE FROM vote_ballots
                WHERE user_id IN (""" + users + ") OR vote_id IN ("
                + "SELECT id FROM votes WHERE post_id IN ("
                + "SELECT id FROM posts WHERE user_id IN (" + users + ")))");
        jdbcTemplate.update("""
                DELETE FROM vote_options
                WHERE vote_id IN (SELECT id FROM votes WHERE post_id IN (
                    SELECT id FROM posts WHERE user_id IN (""" + users + ")))");
        jdbcTemplate.update("""
                DELETE FROM votes WHERE post_id IN (
                    SELECT id FROM posts WHERE user_id IN (""" + users + "))");
        jdbcTemplate.update("DELETE FROM post_likes WHERE user_id IN (" + users + ")");
        jdbcTemplate.update("DELETE FROM feed_dismissals WHERE user_id IN (" + users + ")");
        jdbcTemplate.update("""
                DELETE FROM audit_tasks WHERE target_type = 'post' AND target_id IN (
                    SELECT id FROM posts WHERE user_id IN (""" + users + "))");
        jdbcTemplate.update("DELETE FROM post_images WHERE post_id IN ("
                + "SELECT id FROM posts WHERE user_id IN (" + users + "))");
        jdbcTemplate.update("DELETE FROM posts WHERE user_id IN (" + users + ")");
        jdbcTemplate.update("DELETE FROM pet_care_records WHERE created_by IN (" + users + ")");
        jdbcTemplate.update("DELETE t FROM pet_timeline_items t JOIN pets p ON p.id = t.pet_id "
                + "WHERE p.user_id IN (" + users + ")");
        jdbcTemplate.update("DELETE m FROM pet_milestones m JOIN pets p ON p.id = m.pet_id "
                + "WHERE p.user_id IN (" + users + ")");
        jdbcTemplate.update("DELETE a FROM pet_avatar_configs a JOIN pets p ON p.id = a.pet_id "
                + "WHERE p.user_id IN (" + users + ")");
        jdbcTemplate.update("DELETE FROM pets WHERE user_id IN (" + users + ")");
        jdbcTemplate.update("""
                DELETE t FROM media_cleanup_tasks t
                JOIN media_files m ON m.object_key = t.object_key
                WHERE m.owner_user_id IN (""" + users + ")");
        jdbcTemplate.update("DELETE FROM media_files WHERE owner_user_id IN (" + users + ")");
        jdbcTemplate.update("DELETE FROM pm_user_phone WHERE user_id IN (" + users + ")");
        profileMapper.deleteById(firstUserId);
        if (secondUserId != null)
        {
            profileMapper.deleteById(secondUserId);
        }
        userMapper.deleteById(firstUserId);
        if (secondUserId != null)
        {
            userMapper.deleteById(secondUserId);
        }
    }

    @Test
    void completeCommunityFlow() throws Exception
    {
        String tokenOne = createLoginToken("owner");
        String tokenTwo = createLoginToken("participant");

        mockMvc.perform(get("/api/v1/users/me")
                        .header("Authorization", "Bearer " + tokenOne))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code", is(0)))
                .andExpect(jsonPath("$.data.id", is(firstUserId.toString())));

        mockMvc.perform(get("/api/v1/pets/mine"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/v1/community/feed")
                        .header("Authorization", "Bearer invalid"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code", is(1002)));

        MvcResult petResult = mockMvc.perform(post("/api/v1/pets")
                        .header("Authorization", "Bearer " + tokenOne)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name":"豆包",
                                  "species":"dog",
                                  "breed":"柯基",
                                  "gender":"male",
                                  "birthday":"2023-05-16",
                                  "homeDate":"2023-07-02",
                                  "neutered":true,
                                  "personality":["粘人","爱散步"],
                                  "visibility":"public"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.canEdit", is(true)))
                .andReturn();
        String petId = json(petResult).path("data").path("id").asText();

        MockMultipartFile image = new MockMultipartFile(
                "file", "pet.png", "image/png", pngBytes());
        MvcResult mediaResult = mockMvc.perform(multipart("/api/v1/media/images")
                        .file(image)
                        .header("Authorization", "Bearer " + tokenOne))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status", is("temporary")))
                .andReturn();
        String fileId = json(mediaResult).path("data").path("fileId").asText();

        MvcResult postResult = mockMvc.perform(post("/api/v1/community/posts")
                        .header("Authorization", "Bearer " + tokenOne)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "content":"今天第一次学会在电梯里安静坐好",
                                  "images":[{"fileId":"%s"}],
                                  "petId":"%s",
                                  "petSpecies":"dog"
                                }
                                """.formatted(fileId, petId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.reviewStatus", is("online")))
                .andExpect(jsonPath("$.data.images", hasSize(1)))
                .andExpect(jsonPath("$.data.pet.id", is(petId)))
                .andReturn();
        String postId = json(postResult).path("data").path("id").asText();

        mockMvc.perform(get("/api/v1/community/feed"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.list[0].id", is(postId)))
                .andExpect(jsonPath("$.data.list[0].content", containsString("电梯")));

        mockMvc.perform(get("/api/v1/community/posts/" + postId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.images", hasSize(1)));

        MvcResult reportOne = mockMvc.perform(post("/api/v1/community/reports")
                        .header("Authorization", "Bearer " + tokenTwo)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"targetType":"post","targetId":"%s","reason":"不当内容"}
                                """.formatted(postId)))
                .andExpect(status().isOk())
                .andReturn();
        MvcResult reportTwo = mockMvc.perform(post("/api/v1/community/reports")
                        .header("Authorization", "Bearer " + tokenTwo)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"targetType":"post","targetId":"%s","reason":"重复举报"}
                                """.formatted(postId)))
                .andExpect(status().isOk())
                .andReturn();
        org.assertj.core.api.Assertions.assertThat(
                json(reportOne).path("data").path("id").asText())
                .isEqualTo(json(reportTwo).path("data").path("id").asText());

        MvcResult privatePet = mockMvc.perform(post("/api/v1/pets")
                        .header("Authorization", "Bearer " + tokenOne)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name":"私密宠物",
                                  "species":"cat",
                                  "breed":"中华田园猫",
                                  "gender":"unknown",
                                  "neutered":false,
                                  "personality":["安静"],
                                  "visibility":"private"
                                }
                                """))
                .andExpect(status().isOk())
                .andReturn();
        String privatePetId = json(privatePet).path("data").path("id").asText();
        mockMvc.perform(get("/api/v1/pets/" + privatePetId)
                        .header("Authorization", "Bearer " + tokenTwo))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code", is(4001)));

        mockMvc.perform(post("/api/v1/pets/" + petId + "/avatar")
                        .header("Authorization", "Bearer " + tokenOne)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "baseId":"dog-corgi",
                                  "coatColor":"#E8A25A",
                                  "patternId":"mask",
                                  "patternColor":"#7A4A21",
                                  "eyeColor":"#5B8C5A",
                                  "pawColor":"#F2E3D0",
                                  "tail":"short"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.renderStatus", is("processing")))
                .andExpect(jsonPath("$.data.taskId").isNotEmpty());
        String renderStatus = "";
        for (int attempt = 0; attempt < 20; attempt++)
        {
            MvcResult avatar = mockMvc.perform(get("/api/v1/pets/" + petId + "/avatar")
                            .header("Authorization", "Bearer " + tokenOne))
                    .andExpect(status().isOk())
                    .andReturn();
            renderStatus = json(avatar).path("data").path("renderStatus").asText();
            if ("ready".equals(renderStatus) || "failed".equals(renderStatus))
            {
                break;
            }
            Thread.sleep(100);
        }
        org.assertj.core.api.Assertions.assertThat(renderStatus).isEqualTo("ready");

        mockMvc.perform(post("/api/v1/community/posts/" + postId + "/like")
                        .header("Authorization", "Bearer " + tokenTwo))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.isLiked", is(true)))
                .andExpect(jsonPath("$.data.likeCount", is(1)));

        mockMvc.perform(post("/api/v1/community/posts/" + postId + "/like")
                        .header("Authorization", "Bearer " + tokenTwo))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.likeCount", is(1)));

        MvcResult voteResult = mockMvc.perform(post("/api/v1/community/votes")
                        .header("Authorization", "Bearer " + tokenOne)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "question":"周末应该去公园还是在家休息？",
                                  "options":[
                                    {"text":"去公园"},
                                    {"text":"在家休息"}
                                  ],
                                  "durationHours":24,
                                  "petId":"%s",
                                  "petSpecies":"dog"
                                }
                                """.formatted(petId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.cardType", is("vote")))
                .andReturn();
        JsonNode vote = json(voteResult).path("data");
        String voteId = vote.path("vote").path("id").asText();
        String optionId = vote.path("vote").path("options").get(0).path("id").asText();

        mockMvc.perform(post("/api/v1/community/votes/" + voteId + "/participate")
                        .header("Authorization", "Bearer " + tokenTwo)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"optionId":"%s","reason":"今天状态很好，出去走走"}
                                """.formatted(optionId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.vote.hasVoted", is(true)))
                .andExpect(jsonPath("$.data.vote.totalVotes", is(1)));

        mockMvc.perform(post("/api/v1/community/votes/" + voteId + "/participate")
                        .header("Authorization", "Bearer " + tokenTwo)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"optionId":"%s","reason":"重复投票应被拒绝"}
                                """.formatted(optionId)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code", is(3003)));

        mockMvc.perform(get("/api/v1/community/votes/" + voteId + "/reasons")
                        .header("Authorization", "Bearer " + tokenTwo))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.list", hasSize(1)));

        mockMvc.perform(delete("/api/v1/community/posts/" + postId)
                        .header("Authorization", "Bearer " + tokenOne))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.success", is(true)));
    }

    @Test
    void concurrentPetCreationStopsAtThree() throws Exception
    {
        String token = createLoginToken("owner");
        List<Integer> statuses = runConcurrently(4, () -> mockMvc.perform(post("/api/v1/pets")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name":"并发宠物",
                                  "species":"cat",
                                  "breed":"中华田园猫",
                                  "gender":"unknown",
                                  "neutered":false,
                                  "personality":["安静"],
                                  "visibility":"private"
                                }
                                """))
                .andReturn().getResponse().getStatus());

        org.assertj.core.api.Assertions.assertThat(statuses)
                .containsExactlyInAnyOrder(200, 200, 200, 409);
        org.assertj.core.api.Assertions.assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM pets WHERE user_id = ?", Integer.class, firstUserId))
                .isEqualTo(3);
    }

    @Test
    void concurrentVotingOnlyRecordsOneBallot() throws Exception
    {
        String ownerToken = createLoginToken("owner");
        String participantToken = createLoginToken("participant");
        MvcResult voteResult = mockMvc.perform(post("/api/v1/community/votes")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "question":"并发投票测试",
                                  "options":[{"text":"选项一"},{"text":"选项二"}],
                                  "durationHours":24,
                                  "petSpecies":"other"
                                }
                                """))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode vote = json(voteResult).path("data").path("vote");
        String voteId = vote.path("id").asText();
        String optionId = vote.path("options").get(0).path("id").asText();

        List<Integer> statuses = runConcurrently(8, () -> mockMvc.perform(
                        post("/api/v1/community/votes/" + voteId + "/participate")
                                .header("Authorization", "Bearer " + participantToken)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {"optionId":"%s","reason":"并发提交只能成功一次"}
                                        """.formatted(optionId)))
                .andReturn().getResponse().getStatus());

        org.assertj.core.api.Assertions.assertThat(statuses.stream().filter(code -> code == 200))
                .hasSize(1);
        org.assertj.core.api.Assertions.assertThat(statuses.stream().filter(code -> code == 409))
                .hasSize(7);
        org.assertj.core.api.Assertions.assertThat(jdbcTemplate.queryForObject(
                "SELECT total_votes FROM votes WHERE id = ?", Integer.class, Long.valueOf(voteId)))
                .isEqualTo(1);
        org.assertj.core.api.Assertions.assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM vote_ballots WHERE vote_id = ?",
                Integer.class, Long.valueOf(voteId)))
                .isEqualTo(1);
    }

    private List<Integer> runConcurrently(int count, ThrowingSupplier<Integer> action)
            throws Exception
    {
        ExecutorService executor = Executors.newFixedThreadPool(count);
        CountDownLatch ready = new CountDownLatch(count);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Integer>> futures = new ArrayList<>();
        try
        {
            for (int index = 0; index < count; index++)
            {
                futures.add(executor.submit(() -> {
                    ready.countDown();
                    start.await();
                    return action.get();
                }));
            }
            if (!ready.await(10, TimeUnit.SECONDS))
            {
                throw new IllegalStateException("并发请求未就绪");
            }
            start.countDown();
            List<Integer> statuses = new ArrayList<>();
            for (Future<Integer> future : futures)
            {
                statuses.add(future.get(30, TimeUnit.SECONDS));
            }
            return statuses;
        }
        finally
        {
            start.countDown();
            executor.shutdownNow();
        }
    }

    @FunctionalInterface
    private interface ThrowingSupplier<T>
    {
        T get() throws Exception;
    }

    private String createLoginToken(String prefix) throws Exception
    {
        PmUser user = new PmUser();
        user.setAppId("wx-test");
        user.setOpenid(prefix + "-" + UUID.randomUUID());
        user.setStatus(0);
        user.setCreatedAt(LocalDateTime.now());
        user.setUpdatedAt(LocalDateTime.now());
        userMapper.insert(user);
        profileService.ensureProfile(user.getId());
        if (firstUserId == null)
        {
            firstUserId = user.getId();
        }
        else
        {
            secondUserId = user.getId();
        }

        FrontLoginUser loginUser = new FrontLoginUser();
        loginUser.setUserId(user.getId());
        loginUser.setAppId("wx-test");
        loginUser.setStatus(0);
        loginUser.setPhoneBound(false);
        return tokenService.issue(loginUser).value();
    }

    private JsonNode json(MvcResult result) throws Exception
    {
        return objectMapper.readTree(result.getResponse().getContentAsByteArray());
    }

    private byte[] pngBytes() throws Exception
    {
        BufferedImage image = new BufferedImage(320, 240, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = image.createGraphics();
        graphics.setColor(new Color(0xE8A25A));
        graphics.fillRect(0, 0, 320, 240);
        graphics.dispose();
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        ImageIO.write(image, "png", output);
        return output.toByteArray();
    }
}
