package com.ruoyi.front;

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
 * 个宠档案隐私与照片墙公开（契约 v0.15 / 2026-11-20-pets-me-pet-profile-api）。
 *
 * <p>覆盖：绝育可见性、照片墙公开开关、单张 1-a 照片墙、访客字段过滤与喜爱统计时间字段。</p>
 */
@SpringBootTest(properties = {
        "pets.audit.auto-approve=true",
        "pets.media.local-root=target/test-media",
        "pets.media.public-base-url=http://127.0.0.1:8081"
})
@AutoConfigureMockMvc
class PetPrivacyIntegrationTest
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
            jdbcTemplate.update("DELETE FROM pet_likes WHERE pet_id IN ("
                    + "SELECT id FROM pets WHERE admin_user_id = ?)", userId);
            jdbcTemplate.update("DELETE FROM pet_weekly_stats WHERE pet_id IN ("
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
    @DisplayName("默认不公开绝育状态：作者可见真实值，访客得到 neutered=null 与空照片列表")
    void visitorCannotReadPrivateNeuteredState() throws Exception
    {
        long ownerId = createUser();
        String ownerToken = issueToken(ownerId);
        long petId = createPet(ownerToken, "隐私宠", true, false);

        // 作者本人：真实绝育状态、照片和 1-a 单张墙（只有封面）
        mockMvc.perform(get("/api/v1/pets/" + petId)
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.pet.viewerRole", org.hamcrest.Matchers.is("admin")))
                .andExpect(jsonPath("$.data.pet.neutered", org.hamcrest.Matchers.is(true)))
                .andExpect(jsonPath("$.data.pet.isNeuteredVisible", org.hamcrest.Matchers.is(false)))
                .andExpect(jsonPath("$.data.pet.wallPublic", org.hamcrest.Matchers.is(false)))
                .andExpect(jsonPath("$.data.pet.photos.length()", org.hamcrest.Matchers.is(1)))
                .andExpect(jsonPath("$.data.wall.layoutId", org.hamcrest.Matchers.is("1-a")))
                .andExpect(jsonPath("$.data.wall.mode", org.hamcrest.Matchers.is("multi")))
                .andExpect(jsonPath("$.data.wall.photoIds.length()", org.hamcrest.Matchers.is(1)));

        // 访客：绝育状态、照片和墙配置全部不返回，但封面仍可读
        mockMvc.perform(get("/api/v1/pets/" + petId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.pet.viewerRole", org.hamcrest.Matchers.is("visitor")))
                .andExpect(jsonPath("$.data.pet.neutered").value(org.hamcrest.Matchers.nullValue()))
                .andExpect(jsonPath("$.data.pet.photos.length()", org.hamcrest.Matchers.is(0)))
                .andExpect(jsonPath("$.data.pet.avatarUrl", org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.isEmptyOrNullString())))
                .andExpect(jsonPath("$.data.wall").value(org.hamcrest.Matchers.nullValue()));
    }

    @Test
    @DisplayName("共同养护成员始终可读真实绝育状态与完整照片墙")
    void memberSeesRealPrivacyValues() throws Exception
    {
        long ownerId = createUser();
        long memberId = createUser();
        String ownerToken = issueToken(ownerId);
        String memberToken = issueToken(memberId);
        long petId = createPet(ownerToken, "共养隐私宠", true, false);

        mockMvc.perform(post("/api/v1/pets/" + petId + "/members")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":\"" + memberId + "\"}"))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/v1/pets/" + petId)
                        .header("Authorization", "Bearer " + memberToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.pet.viewerRole", org.hamcrest.Matchers.is("member")))
                .andExpect(jsonPath("$.data.pet.neutered", org.hamcrest.Matchers.is(true)))
                .andExpect(jsonPath("$.data.pet.photos.length()", org.hamcrest.Matchers.is(1)))
                .andExpect(jsonPath("$.data.wall.layoutId", org.hamcrest.Matchers.is("1-a")));
    }

    @Test
    @DisplayName("PATCH 单独切换两个公开开关，其他档案字段不变")
    void patchTogglesVisibilityOnlyForGivenFields() throws Exception
    {
        long ownerId = createUser();
        String ownerToken = issueToken(ownerId);
        long petId = createPet(ownerToken, "改开关宠", true, false);

        mockMvc.perform(patch("/api/v1/pets/" + petId)
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"isNeuteredVisible\":true,\"wallPublic\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.pet.name", org.hamcrest.Matchers.is("改开关宠")))
                .andExpect(jsonPath("$.data.pet.isNeuteredVisible", org.hamcrest.Matchers.is(true)))
                .andExpect(jsonPath("$.data.pet.wallPublic", org.hamcrest.Matchers.is(true)));

        mockMvc.perform(get("/api/v1/pets/" + petId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.pet.neutered", org.hamcrest.Matchers.is(true)))
                .andExpect(jsonPath("$.data.pet.photos.length()", org.hamcrest.Matchers.is(1)))
                .andExpect(jsonPath("$.data.wall.layoutId", org.hamcrest.Matchers.is("1-a")));
    }

    @Test
    @DisplayName("照片墙允许保存 1-a 单张模板")
    void wallAcceptsSinglePhotoLayout() throws Exception
    {
        long ownerId = createUser();
        String ownerToken = issueToken(ownerId);
        long petId = createPet(ownerToken, "单张墙宠", true, true);

        MvcResult detail = mockMvc.perform(get("/api/v1/pets/" + petId)
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andReturn();
        String photoId = json(detail).path("data").path("pet").path("photos").get(0).path("id").asText();

        mockMvc.perform(put("/api/v1/pets/" + petId + "/wall")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"layoutId":"1-a","mode":"multi","photoIds":["%s"],"gap":3}
                                """.formatted(photoId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.layoutId", org.hamcrest.Matchers.is("1-a")))
                .andExpect(jsonPath("$.data.photoIds.length()", org.hamcrest.Matchers.is(1)));

        // 单图切割模式仍只接受 4/9 张模板
        mockMvc.perform(put("/api/v1/pets/" + petId + "/wall")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"layoutId":"1-a","mode":"single","singlePhotoId":"%s","gap":3}
                                """.formatted(photoId)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("喜爱统计返回 weekEnd 与非空 updatedAt")
    void popularityReturnsWeekRangeAndUpdatedAt() throws Exception
    {
        long ownerId = createUser();
        String ownerToken = issueToken(ownerId);
        long petId = createPet(ownerToken, "喜爱宠", true, true);

        mockMvc.perform(get("/api/v1/pets/" + petId + "/popularity"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.weekStart", org.hamcrest.Matchers.matchesPattern("\\d{4}-\\d{2}-\\d{2}")))
                .andExpect(jsonPath("$.data.weekEnd", org.hamcrest.Matchers.matchesPattern("\\d{4}-\\d{2}-\\d{2}")))
                .andExpect(jsonPath("$.data.updatedAt", org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.isEmptyOrNullString())))
                .andExpect(jsonPath("$.data.likeCount", org.hamcrest.Matchers.is(0)))
                .andExpect(jsonPath("$.data.weeklyLikeCount", org.hamcrest.Matchers.is(0)));
    }

    // ------------------------------------------------------------------ 辅助

    private long createPet(String token, String name, boolean neutered, boolean visible) throws Exception
    {
        String fileId = uploadImage(token);
        MvcResult result = mockMvc.perform(post("/api/v1/pets")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"%s","categoryId":"cat-1","gender":"female","neutered":%s,
                                 "isNeuteredVisible":%s,"wallPublic":%s,"personality":["安静"],
                                 "avatarFileId":"%s","photos":[{"fileId":"%s"}],"sortOrder":0}
                                """.formatted(name, neutered, visible, visible, fileId, fileId)))
                .andExpect(status().isOk())
                .andReturn();
        return json(result).path("data").path("pet").path("id").asLong();
    }

    private Long createUser()
    {
        PmUser user = new PmUser();
        user.setAppId("wx-test");
        user.setOpenid("privacy-" + UUID.randomUUID());
        user.setStatus(0);
        user.setCreatedAt(LocalDateTime.now());
        user.setUpdatedAt(LocalDateTime.now());
        userMapper.insert(user);
        jdbcTemplate.update("""
                INSERT INTO pm_user_profile (user_id, public_user_no, nickname, avatar_url, bio,
                    gender, is_gender_visible, post_count, like_count, created_vote_count,
                    pet_count, follower_count, following_count, created_at, updated_at)
                VALUES (?, ?, ?, '', '', 0, 0, 0, 0, 0, 0, 0, 0, NOW(3), NOW(3))
                """, user.getId(), "PV" + user.getId(), "隐私测试" + user.getId());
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
