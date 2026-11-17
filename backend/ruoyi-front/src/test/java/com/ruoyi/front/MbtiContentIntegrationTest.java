package com.ruoyi.front;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ruoyi.front.domain.entity.PmUser;
import com.ruoyi.front.mapper.PmUserMapper;
import com.ruoyi.front.security.FrontLoginUser;
import com.ruoyi.front.security.IMiniProgramTokenService;
import com.ruoyi.pets.mapper.PmUserProfileMapper;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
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

/**
 * 分类树与性格测试接口的端到端验证（schema v3.0）。
 */
@SpringBootTest(properties = {
        "pets.media.local-root=target/test-media",
        "pets.media.public-base-url=http://127.0.0.1:8081"
})
@AutoConfigureMockMvc
class MbtiContentIntegrationTest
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
    private final List<Long> createdPetIds = new ArrayList<>();

    @AfterEach
    void cleanUp()
    {
        for (Long petId : createdPetIds)
        {
            jdbcTemplate.update("DELETE FROM pet_mbti_results WHERE pet_id = ?", petId);
            jdbcTemplate.update("DELETE FROM pets WHERE id = ?", petId);
        }
        createdPetIds.clear();
        for (Long userId : createdUserIds)
        {
            profileMapper.deleteById(userId);
            userMapper.deleteById(userId);
        }
        createdUserIds.clear();
    }

    @Test
    void categoryTreeIsPublicAndCarriesAliasesAndDisabledFlags() throws Exception
    {
        mockMvc.perform(get("/api/v1/pet-categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code", org.hamcrest.Matchers.is(0)))
                .andExpect(jsonPath("$.data.length()", org.hamcrest.Matchers.is(10)))
                .andExpect(jsonPath("$.data[0].id", org.hamcrest.Matchers.is("cat")))
                .andExpect(jsonPath("$.data[0].children.length()", org.hamcrest.Matchers.is(29)))
                .andExpect(jsonPath("$.data[0].children[1].aliases[0]", org.hamcrest.Matchers.is("大橘")))
                .andExpect(jsonPath("$.data[1].children[1].name", org.hamcrest.Matchers.is("贵宾犬")))
                .andExpect(jsonPath("$.data[9].id", org.hamcrest.Matchers.is("large-wildcat")))
                .andExpect(jsonPath("$.data[9].enabled", org.hamcrest.Matchers.is(false)))
                .andExpect(jsonPath("$.data[9].children.length()", org.hamcrest.Matchers.is(7)));
    }

    @Test
    void questionBankRequiresLoginAndOnlyServesCatAndDog() throws Exception
    {
        mockMvc.perform(get("/api/v1/mbti/questions").param("species", "cat"))
                .andExpect(status().isUnauthorized());

        String token = issueToken(createUser());
        mockMvc.perform(get("/api/v1/mbti/questions")
                        .param("species", "cat")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()", org.hamcrest.Matchers.is(36)))
                .andExpect(jsonPath("$.data[0].options.length()", org.hamcrest.Matchers.is(2)))
                .andExpect(jsonPath("$.data[?(@.isTiebreaker == true)]", org.hamcrest.Matchers.hasSize(4)));

        mockMvc.perform(get("/api/v1/mbti/questions")
                        .param("species", "rabbit")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code", org.hamcrest.Matchers.is(4004)));
    }

    @Test
    void saveResultWritesSnapshotAndPetProjection() throws Exception
    {
        long userId = createUser();
        String token = issueToken(userId);
        long petId = createPet(userId, "dog");

        mockMvc.perform(post("/api/v1/pets/" + petId + "/mbti-results")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validResultJson()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.petId", org.hamcrest.Matchers.is(Long.toString(petId))))
                .andExpect(jsonPath("$.data.result.typeCode", org.hamcrest.Matchers.is("SHADOW")))
                .andExpect(jsonPath("$.data.result.typeName", org.hamcrest.Matchers.is("跟脚小尾巴")));

        Map<String, Object> pet = jdbcTemplate.queryForMap(
                "SELECT mbti_type_code, mbti_bit_key, mbti_tested_at FROM pets WHERE id = ?", petId);
        assertThat(pet.get("mbti_type_code")).isEqualTo("SHADOW");
        assertThat(pet.get("mbti_bit_key")).isEqualTo("1100");
        assertThat(pet.get("mbti_tested_at")).isNotNull();

        mockMvc.perform(get("/api/v1/pets/" + petId + "/mbti-results")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()", org.hamcrest.Matchers.is(1)));

        mockMvc.perform(get("/api/v1/pets/" + petId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.pet.mbti.typeCode", org.hamcrest.Matchers.is("SHADOW")))
                .andExpect(jsonPath("$.data.pet.mbti.typeName", org.hamcrest.Matchers.is("跟脚小尾巴")));
    }

    @Test
    void saveResultRejectsNonOwnerUnsupportedCategoryAndTamperedType() throws Exception
    {
        long ownerId = createUser();
        long otherId = createUser();
        String ownerToken = issueToken(ownerId);
        String otherToken = issueToken(otherId);
        long petId = createPet(ownerId, "dog");

        mockMvc.perform(post("/api/v1/pets/" + petId + "/mbti-results")
                        .header("Authorization", "Bearer " + otherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validResultJson()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code", org.hamcrest.Matchers.is(4003)));

        long rabbitPetId = createPet(ownerId, "rabbit");
        mockMvc.perform(post("/api/v1/pets/" + rabbitPetId + "/mbti-results")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validResultJson()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code", org.hamcrest.Matchers.is(4005)));

        mockMvc.perform(post("/api/v1/pets/" + petId + "/mbti-results")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validResultJson().replace("\"typeCode\":\"SHADOW\"", "\"typeCode\":\"GOGO\"")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code", org.hamcrest.Matchers.is(4004)));
    }

    private Long createUser()
    {
        PmUser user = new PmUser();
        user.setAppId("wx-test");
        user.setOpenid("mbti-" + UUID.randomUUID());
        user.setStatus(0);
        user.setCreatedAt(LocalDateTime.now());
        user.setUpdatedAt(LocalDateTime.now());
        userMapper.insert(user);
        jdbcTemplate.update("""
                INSERT INTO pm_user_profile (user_id, public_user_no, nickname, avatar_url, bio,
                    gender, is_gender_visible, post_count, like_count, created_vote_count,
                    pet_count, follower_count, following_count, created_at, updated_at)
                VALUES (?, ?, ?, '', '', 0, 0, 0, 0, 0, 0, 0, 0, NOW(3), NOW(3))
                """, user.getId(), "MB" + user.getId(), "测试用户" + user.getId());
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

    private long createPet(long adminUserId, String categoryL1Id)
    {
        int sortOrder = createdPetIds.size() % 3;
        jdbcTemplate.update("""
                INSERT INTO pets (admin_user_id, name, category_l1_id, category_id,
                    category_name_snapshot, personality, avatar_file_id, avatar_url, sort_order,
                    created_by, updated_by)
                VALUES (?, '测试宠物', ?, ?, '狸花猫', JSON_ARRAY('粘人'), 1,
                    'https://example.test/a.png', ?, ?, ?)
                """, adminUserId, categoryL1Id, categoryL1Id + "-1", sortOrder, adminUserId, adminUserId);
        Long petId = jdbcTemplate.queryForObject(
                "SELECT id FROM pets WHERE admin_user_id = ? ORDER BY id DESC LIMIT 1",
                Long.class, adminUserId);
        createdPetIds.add(petId);
        return petId;
    }

    /** 1100：E 高、A 高、B 低、N 低，四维各 4 道基础题、无平局。 */
    private String validResultJson() throws Exception
    {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("bitKey", "1100");
        result.put("typeCode", "SHADOW");
        result.put("typeName", "跟脚小尾巴");
        Map<String, Object> scores = new LinkedHashMap<>();
        Map<String, Object> percentages = new LinkedHashMap<>();
        Map<String, Object> dimensions = new LinkedHashMap<>();
        List<Map<String, Object>> answers = new ArrayList<>();
        List<Map<String, Object>> snapshot = new ArrayList<>();
        for (String dimension : List.of("E", "A", "B", "N"))
        {
            boolean high = "E".equals(dimension) || "A".equals(dimension);
            scores.put(dimension, Map.of("high", high ? 4 : 0, "low", high ? 0 : 4));
            percentages.put(dimension, Map.of("high", high ? 100 : 0, "low", high ? 0 : 100));
            dimensions.put(dimension, Map.of(
                    "label", dimension,
                    "highLabel", "高",
                    "lowLabel", "低",
                    "selectedPole", high ? "high" : "low",
                    "selectedLabel", high ? "高" : "低"));
            for (int index = 1; index <= 4; index++)
            {
                String questionId = dimension + "D" + index;
                answers.add(Map.of(
                        "questionId", questionId,
                        "dimension", dimension,
                        "question", "题干",
                        "pole", high ? "high" : "low",
                        "selectedText", "选项",
                        "isTiebreaker", false));
                snapshot.add(Map.of(
                        "id", questionId,
                        "species", "dog",
                        "dimension", dimension,
                        "question", "题干",
                        "options", List.of(
                                Map.of("key", "a", "pole", "high", "text", "选项A"),
                                Map.of("key", "b", "pole", "low", "text", "选项B")),
                        "isTiebreaker", false,
                        "enabled", true));
            }
        }
        result.put("scores", scores);
        result.put("percentages", percentages);
        result.put("dimensions", dimensions);
        result.put("tieBreaks", List.of());
        result.put("questionSnapshot", snapshot);
        result.put("answers", answers);
        return objectMapper.writeValueAsString(Map.of("result", result));
    }
}
