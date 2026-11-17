package com.ruoyi.front;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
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
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

/**
 * 宠物分类与性格测试接口的端到端验证。
 *
 * <p>依赖已执行 sql/pets-me-community-*.sql 全量脚本的本地 MySQL（默认库 pets_me），
 * 以及本地 Redis。分类树与题库内容由种子脚本提供，测试只校验接口装配和结果落库。</p>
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
                .andExpect(jsonPath("$.code", equalsZero()))
                .andExpect(jsonPath("$.data.length()", org.hamcrest.Matchers.is(10)))
                .andExpect(jsonPath("$.data[0].id", org.hamcrest.Matchers.is("cat")))
                .andExpect(jsonPath("$.data[0].children.length()", org.hamcrest.Matchers.is(29)))
                .andExpect(jsonPath("$.data[0].children[1].aliases[0]",
                        org.hamcrest.Matchers.is("大橘")))
                .andExpect(jsonPath("$.data[1].children[1].name", org.hamcrest.Matchers.is("贵宾犬")))
                .andExpect(jsonPath("$.data[1].children[1].aliases[0]",
                        org.hamcrest.Matchers.is("泰迪")))
                .andExpect(jsonPath("$.data[9].id", org.hamcrest.Matchers.is("large-wildcat")))
                .andExpect(jsonPath("$.data[9].enabled", org.hamcrest.Matchers.is(false)))
                .andExpect(jsonPath("$.data[9].children.length()", org.hamcrest.Matchers.is(7)))
                .andExpect(jsonPath("$.data[7].children[4].enabled", org.hamcrest.Matchers.is(true)));
    }

    @Test
    void questionBankRequiresLoginAndOnlyServesCatAndDog() throws Exception
    {
        mockMvc.perform(get("/api/v1/mbti/questions").param("species", "cat"))
                .andExpect(status().isUnauthorized());

        String token = issueToken();
        mockMvc.perform(get("/api/v1/mbti/questions")
                        .param("species", "cat")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code", equalsZero()))
                .andExpect(jsonPath("$.data.length()", org.hamcrest.Matchers.is(36)))
                .andExpect(jsonPath("$.data[0].options.length()", org.hamcrest.Matchers.is(2)))
                .andExpect(jsonPath("$.data[?(@.isTiebreaker == true)]",
                        org.hamcrest.Matchers.hasSize(4)));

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

        MvcResult saved = mockMvc.perform(post("/api/v1/pets/" + petId + "/mbti-results")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validResultJson()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code", equalsZero()))
                .andExpect(jsonPath("$.data.petId", org.hamcrest.Matchers.is(Long.toString(petId))))
                .andExpect(jsonPath("$.data.result.typeCode", org.hamcrest.Matchers.is("SHADOW")))
                .andExpect(jsonPath("$.data.result.typeName",
                        org.hamcrest.Matchers.is("跟脚小尾巴")))
                .andExpect(jsonPath("$.data.result.bitKey", org.hamcrest.Matchers.is("1100")))
                .andReturn();
        assertThat(json(saved).path("data").path("id").asText()).isNotBlank();

        Map<String, Object> pet = jdbcTemplate.queryForMap(
                "SELECT mbti_type_code, mbti_bit_key, mbti_tested_at FROM pets WHERE id = ?", petId);
        assertThat(pet.get("mbti_type_code")).isEqualTo("SHADOW");
        assertThat(pet.get("mbti_bit_key")).isEqualTo("1100");
        assertThat(pet.get("mbti_tested_at")).isNotNull();

        Integer rows = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM pet_mbti_results WHERE pet_id = ? AND test_version = 'v1'",
                Integer.class, petId);
        assertThat(rows).isEqualTo(1);

        mockMvc.perform(get("/api/v1/pets/" + petId + "/mbti-results")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()", org.hamcrest.Matchers.is(1)))
                .andExpect(jsonPath("$.data[0].result.typeName",
                        org.hamcrest.Matchers.is("跟脚小尾巴")));
    }

    @Test
    void saveResultRejectsNonOwnerAndUnsupportedCategoryAndTamperedType() throws Exception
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

        // 端上把类型词改错时必须拒绝，避免脏数据进历史记录。
        mockMvc.perform(post("/api/v1/pets/" + petId + "/mbti-results")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validResultJson().replace("\"typeCode\": \"SHADOW\"",
                                "\"typeCode\": \"GOGO\"")))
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
        // pm_user_profile 的 v3 列（public_user_no 等）尚未进入旧 ProfileService，
        // 本用例只验证分类与性格测试，这里直接用 SQL 补一条最小资料行。
        jdbcTemplate.update(
                "INSERT INTO pm_user_profile (user_id, public_user_no, nickname, avatar_url, bio,"
                        + " post_count, like_count, created_vote_count, pet_count, follower_count,"
                        + " following_count, created_at, updated_at)"
                        + " VALUES (?, ?, ?, '', '', 0, 0, 0, 0, 0, 0, NOW(3), NOW(3))",
                user.getId(), "PB" + user.getId(), "测试用户" + user.getId());
        createdUserIds.add(user.getId());
        return user.getId();
    }

    private String issueToken()
    {
        return issueToken(createUser());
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
        String categoryId = categoryL1Id + "-1";
        jdbcTemplate.update("""
                INSERT INTO pets (admin_user_id, name, category_l1_id, category_id,
                    category_name_snapshot, personality, avatar_file_id, avatar_url, sort_order,
                    created_by, updated_by)
                VALUES (?, ?, ?, ?, ?, JSON_ARRAY('粘人'), 1, 'https://example.test/a.png',
                    (SELECT next_sort FROM (
                        SELECT COALESCE(MAX(sort_order) + 1, 0) AS next_sort
                          FROM pets WHERE admin_user_id = ?) AS slot), ?, ?)
                """,
                adminUserId, "测试宠物", categoryL1Id, categoryId, "狸花猫", adminUserId,
                adminUserId, adminUserId);
        Long petId = jdbcTemplate.queryForObject("SELECT id FROM pets WHERE admin_user_id = ? "
                + "ORDER BY id DESC LIMIT 1", Long.class, adminUserId);
        createdPetIds.add(petId);
        return petId;
    }

    private JsonNode json(MvcResult result) throws Exception
    {
        return objectMapper.readTree(result.getResponse().getContentAsString(StandardCharsets.UTF_8));
    }

    private org.hamcrest.Matcher<Integer> equalsZero()
    {
        return org.hamcrest.Matchers.is(0);
    }

    /** 1100：E 高、A 高、B 低、N 低，四维各 4 道基础题、无平局。 */
    private String validResultJson()
    {
        Map<String, String> dimensions = Map.of(
                "E", dimension("精力", "活跃", "安静", "high", "活跃"),
                "A", dimension("依恋", "粘人", "独立", "high", "粘人"),
                "B", dimension("胆量", "胆大", "胆小", "low", "胆小"),
                "N", dimension("情绪", "敏感", "稳定", "low", "稳定"));
        Map<String, String> scores = Map.of(
                "E", "{\"high\":4,\"low\":0}",
                "A", "{\"high\":4,\"low\":0}",
                "B", "{\"high\":0,\"low\":4}",
                "N", "{\"high\":0,\"low\":4}");
        Map<String, String> percentages = Map.of(
                "E", "{\"high\":100,\"low\":0}",
                "A", "{\"high\":100,\"low\":0}",
                "B", "{\"high\":0,\"low\":100}",
                "N", "{\"high\":0,\"low\":100}");

        StringBuilder answers = new StringBuilder("[");
        boolean firstAnswer = true;
        for (String dimension : List.of("E", "A", "B", "N"))
        {
            String pole = "E".equals(dimension) || "A".equals(dimension) ? "high" : "low";
            for (int index = 1; index <= 4; index++)
            {
                if (!firstAnswer)
                {
                    answers.append(',');
                }
                firstAnswer = false;
                answers.append("""
                        {"questionId":"%sC%d","dimension":"%s","question":"题干","pole":"%s","selectedText":"选项","isTiebreaker":false}"""
                        .formatted(dimension, index, dimension, pole));
            }
        }
        answers.append(']');

        return """
                {
                  "result": {
                    "bitKey": "1100",
                    "typeCode": "SHADOW",
                    "typeName": "跟脚小尾巴",
                    "scores": {%s},
                    "percentages": {%s},
                    "dimensions": {%s},
                    "tieBreaks": [],
                    "questionSnapshot": %s,
                    "answers": %s
                  }
                }
                """.formatted(
                joinObject(scores),
                joinObject(percentages),
                joinObject(dimensions),
                snapshotJson(),
                answers);
    }

    /** 16 道基础题的题目快照，与作答一一对应。 */
    private String snapshotJson()
    {
        StringBuilder snapshot = new StringBuilder("[");
        boolean firstQuestion = true;
        for (String dimension : List.of("E", "A", "B", "N"))
        {
            for (int index = 1; index <= 4; index++)
            {
                if (!firstQuestion)
                {
                    snapshot.append(',');
                }
                firstQuestion = false;
                snapshot.append("""
                        {"id":"%sC%d","species":"dog","dimension":"%s","question":"题干","options":[{"key":"a","pole":"high","text":"选项A"},{"key":"b","pole":"low","text":"选项B"}],"isTiebreaker":false,"enabled":true}"""
                        .formatted(dimension, index, dimension));
            }
        }
        snapshot.append(']');
        return snapshot.toString();
    }

    private String dimension(String label, String highLabel, String lowLabel, String pole, String poleLabel)
    {
        return """
                {"label":"%s","highLabel":"%s","lowLabel":"%s","selectedPole":"%s","selectedLabel":"%s"}"""
                .formatted(label, highLabel, lowLabel, pole, poleLabel);
    }

    private String joinObject(Map<String, String> entries)
    {
        StringBuilder builder = new StringBuilder();
        boolean first = true;
        for (String dimension : List.of("E", "A", "B", "N"))
        {
            if (!first)
            {
                builder.append(',');
            }
            first = false;
            builder.append('"').append(dimension).append("\":").append(entries.get(dimension));
        }
        return builder.toString();
    }
}
