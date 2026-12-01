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
 * 照片墙两步写入回归（缺陷：{@code PUT /pets/{petId}/wall} 返回 400）。
 *
 * <p>小程序保存照片墙是「先 {@code PATCH /pets/{petId}} 整体替换照片，再
 * {@code PUT /pets/{petId}/wall} 保存墙体」，第二步携带的是先前读到的 {@code pet_photos.id}。
 * 历史实现整体删除再插入会让这些 ID 失效，第二步被判成「照片不属于该宠物」返回 400。
 * 本用例锁定：照片整体替换必须复用同一 media_file 的照片 ID，只有被引用照片确实删除时才重置照片墙。</p>
 *
 * <p>依赖已执行全部 sql 脚本的本地 MySQL（默认库 pets_me）与本地 Redis。</p>
 */
@SpringBootTest(properties = {
        "pets.audit.auto-approve=true",
        "pets.media.local-root=target/test-media",
        "pets.media.public-base-url=http://127.0.0.1:8081"
})
@AutoConfigureMockMvc
class PetWallIntegrationTest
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
            jdbcTemplate.update("""
                    DELETE FROM pet_photo_walls WHERE pet_id IN (
                        SELECT id FROM pets WHERE admin_user_id = ?)""", userId);
            jdbcTemplate.update("""
                    DELETE FROM pet_photos WHERE pet_id IN (
                        SELECT id FROM pets WHERE admin_user_id = ?)""", userId);
            jdbcTemplate.update("DELETE FROM pets WHERE admin_user_id = ?", userId);
            jdbcTemplate.update("DELETE FROM media_cleanup_tasks WHERE object_key IN ("
                    + "SELECT object_key FROM media_files WHERE owner_user_id = ?)", userId);
            jdbcTemplate.update("DELETE FROM media_files WHERE owner_user_id = ?", userId);
            profileMapper.deleteById(userId);
            userMapper.deleteById(userId);
        }
        createdUserIds.clear();
    }

    @Test
    void saveWallAfterPhotoReplace() throws Exception
    {
        long ownerId = createUser();
        String token = issueToken(ownerId);

        String firstFileId = uploadImage(token);
        String secondFileId = uploadImage(token);
        String petId = createPet(token, firstFileId, secondFileId);

        JsonNode detail = petDetail(token, petId);
        List<String> photoIds = photoIds(detail);
        assertThat(photoIds).hasSize(2);
        String firstPhotoId = photoIds.get(0);
        String secondPhotoId = photoIds.get(1);
        assertThat(detail.path("data").path("wall").isNull()).isTrue();

        // 第一步：前端整体替换照片（内容不变），照片 ID 必须保持不变
        patchPhotos(token, petId, firstFileId, secondFileId);
        assertThat(photoIds(petDetail(token, petId)))
                .containsExactly(firstPhotoId, secondPhotoId);

        // 第二步：用草稿里的照片 ID 保存照片墙，必须成功（历史缺陷在这里 400）
        JsonNode saved = saveWall(token, petId, """
                {"layoutId":"3-a","mode":"multi","photoIds":["%s","%s","%s"],
                 "singlePhotoId":"%s","gap":3}
                """.formatted(firstPhotoId, secondPhotoId, firstPhotoId, firstPhotoId));
        assertThat(saved.path("data").path("layoutId").asText()).isEqualTo("3-a");

        // 重复保存照片：未被引用的照片删除不应清空照片墙
        String thirdFileId = uploadImage(token);
        patchPhotos(token, petId, firstFileId, secondFileId, thirdFileId);
        assertThat(photoIds(petDetail(token, petId))).startsWith(firstPhotoId, secondPhotoId);
        assertThat(petDetail(token, petId).path("data").path("wall").path("layoutId").asText())
                .isEqualTo("3-a");

        // 顺序调整同样复用照片 ID，照片墙继续有效
        patchPhotos(token, petId, secondFileId, firstFileId, thirdFileId);
        List<String> reordered = photoIds(petDetail(token, petId));
        assertThat(reordered).containsExactly(secondPhotoId, firstPhotoId, reordered.get(2));
        saveWall(token, petId, """
                {"layoutId":"3-a","mode":"multi","photoIds":["%s","%s","%s"],
                 "singlePhotoId":"%s","gap":3}
                """.formatted(secondPhotoId, firstPhotoId, secondPhotoId, secondPhotoId));

        // 被照片墙引用的照片真被删除时，照片墙必须重置，避免悬挂引用
        patchPhotos(token, petId, secondFileId, thirdFileId);
        assertThat(petDetail(token, petId).path("data").path("wall").isNull()).isTrue();

        // 单图模式：草稿里的照片 ID 依旧可用
        patchPhotos(token, petId, secondFileId, thirdFileId);
        saveWall(token, petId, """
                {"layoutId":"4-a","mode":"single","photoIds":["%s"],
                 "singlePhotoId":"%s","gap":3}
                """.formatted(secondPhotoId, secondPhotoId));
        assertThat(petDetail(token, petId).path("data").path("wall").path("mode").asText())
                .isEqualTo("single");

        // 照片墙模板与照片数不匹配仍要按业务错误拒绝
        mockMvc.perform(put("/api/v1/pets/" + petId + "/wall")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"layoutId":"4-a","mode":"multi","photoIds":["%s"],"gap":3}
                                """.formatted(secondPhotoId)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code", org.hamcrest.Matchers.is(1001)));

        // 非本宠物的照片 ID 仍必须拒绝
        mockMvc.perform(put("/api/v1/pets/" + petId + "/wall")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"layoutId":"1-a","mode":"multi","photoIds":["99999999"],"gap":3}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code", org.hamcrest.Matchers.is(1001)));

        mockMvc.perform(delete("/api/v1/pets/" + petId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }

    // ------------------------------------------------------------------ 辅助

    private JsonNode petDetail(String token, String petId) throws Exception
    {
        MvcResult result = mockMvc.perform(get("/api/v1/pets/" + petId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        return json(result);
    }

    private List<String> photoIds(JsonNode detail)
    {
        List<String> ids = new ArrayList<>();
        for (JsonNode photo : detail.path("data").path("pet").path("photos"))
        {
            ids.add(photo.path("id").asText());
        }
        return ids;
    }

    private void patchPhotos(String token, String petId, String... fileIds) throws Exception
    {
        StringBuilder photos = new StringBuilder();
        for (String fileId : fileIds)
        {
            if (photos.length() > 0)
            {
                photos.append(',');
            }
            photos.append("{\"fileId\":\"").append(fileId).append("\"}");
        }
        mockMvc.perform(patch("/api/v1/pets/" + petId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"avatarFileId\":\"" + fileIds[0] + "\",\"photos\":["
                                + photos + "]}"))
                .andExpect(status().isOk());
    }

    private JsonNode saveWall(String token, String petId, String body) throws Exception
    {
        MvcResult result = mockMvc.perform(put("/api/v1/pets/" + petId + "/wall")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andReturn();
        return json(result);
    }

    private String createPet(String token, String firstFileId, String secondFileId) throws Exception
    {
        MvcResult created = mockMvc.perform(post("/api/v1/pets")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"照片墙回归","categoryId":"dog-4","gender":"male",
                                 "birthday":"2024-01-01","homeDate":"","neutered":false,
                                 "personality":["粘人"],"intro":"",
                                 "avatarFileId":"%s",
                                 "photos":[{"fileId":"%s"},{"fileId":"%s"}],"sortOrder":0}
                                """.formatted(firstFileId, firstFileId, secondFileId)))
                .andExpect(status().isOk())
                .andReturn();
        return json(created).path("data").path("pet").path("id").asText();
    }

    private Long createUser()
    {
        PmUser user = new PmUser();
        user.setAppId("wx-test");
        user.setOpenid("pets-wall-" + UUID.randomUUID());
        user.setStatus(0);
        user.setCreatedAt(LocalDateTime.now());
        user.setUpdatedAt(LocalDateTime.now());
        userMapper.insert(user);
        jdbcTemplate.update("""
                INSERT INTO pm_user_profile (user_id, public_user_no, nickname, avatar_url, bio,
                    gender, is_gender_visible, post_count, like_count, created_vote_count,
                    pet_count, follower_count, following_count, created_at, updated_at)
                VALUES (?, ?, ?, '', '', 0, 0, 0, 0, 0, 0, 0, 0, NOW(3), NOW(3))
                """, user.getId(), "PW" + user.getId(), "墙用户" + user.getId());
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
            graphics.setColor(new Color(0xB58A5C));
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
