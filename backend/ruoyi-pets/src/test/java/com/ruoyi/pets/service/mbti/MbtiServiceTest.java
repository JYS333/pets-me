package com.ruoyi.pets.service.mbti;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ruoyi.pets.domain.PetsErrorCode;
import com.ruoyi.pets.domain.entity.MbtiQuestion;
import com.ruoyi.pets.domain.entity.MbtiType;
import com.ruoyi.pets.domain.entity.PetMbtiResult;
import com.ruoyi.pets.domain.mbti.MbtiModels;
import com.ruoyi.pets.domain.query.PetMbtiTarget;
import com.ruoyi.pets.domain.result.MbtiResponses.ResultRecord;
import com.ruoyi.pets.exception.PetsBusinessException;
import com.ruoyi.pets.mapper.MbtiQuestionMapper;
import com.ruoyi.pets.mapper.MbtiTypeMapper;
import com.ruoyi.pets.mapper.PetMbtiResultMapper;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class MbtiServiceTest
{
    private static final long USER_ID = 7L;
    private static final long PET_ID = 21L;

    @Mock
    private MbtiQuestionMapper questionMapper;
    @Mock
    private MbtiTypeMapper typeMapper;
    @Mock
    private PetMbtiResultMapper resultMapper;

    private MbtiService mbtiService;

    @BeforeEach
    void setUp()
    {
        mbtiService = new MbtiService(questionMapper, typeMapper, resultMapper, new ObjectMapper());
    }

    @Test
    void listQuestionsRejectsUnsupportedSpecies()
    {
        assertThatThrownBy(() -> mbtiService.listQuestions("rabbit"))
                .isInstanceOf(PetsBusinessException.class)
                .hasFieldOrPropertyWithValue("code", PetsErrorCode.MBTI_RESULT_INVALID);
        assertThatThrownBy(() -> mbtiService.listQuestions(null))
                .isInstanceOf(PetsBusinessException.class);
    }

    @Test
    void listQuestionsFailsWhenBankIsEmpty()
    {
        when(questionMapper.selectActiveVersion("cat")).thenReturn(null);

        assertThatThrownBy(() -> mbtiService.listQuestions("cat"))
                .isInstanceOf(PetsBusinessException.class)
                .hasFieldOrPropertyWithValue("code", PetsErrorCode.MBTI_CONTENT_UNAVAILABLE);
    }

    @Test
    void listQuestionsMapsBankRowsAndSkipsBrokenOptions()
    {
        when(questionMapper.selectActiveVersion("cat")).thenReturn("v1");
        when(questionMapper.selectList(any())).thenReturn(List.of(
                questionRow("EC1", "E", false, "v1",
                        "[{\"key\":\"a\",\"pole\":\"high\",\"text\":\"跑酷或嚎叫\"},"
                                + "{\"key\":\"b\",\"pole\":\"low\",\"text\":\"一起睡着\"}]"),
                questionRow("EC0", "E", true, "v1", "不是 JSON")));

        List<MbtiModels.Question> questions = mbtiService.listQuestions("CAT");

        assertThat(questions).hasSize(1);
        assertThat(questions.get(0).id()).isEqualTo("EC1");
        assertThat(questions.get(0).isTiebreaker()).isFalse();
        assertThat(questions.get(0).options()).hasSize(2);
        assertThat(questions.get(0).options().get(1).pole()).isEqualTo("low");
    }

    @Test
    void saveResultRejectsNonOwner()
    {
        when(resultMapper.lockTarget(PET_ID)).thenReturn(pet(USER_ID + 1, "cat"));

        assertThatThrownBy(() -> mbtiService.saveResult(USER_ID, PET_ID, validResult()))
                .isInstanceOf(PetsBusinessException.class)
                .hasFieldOrPropertyWithValue("code", PetsErrorCode.NOT_PET_OWNER);
        verify(resultMapper, never()).insert(any(PetMbtiResult.class));
    }

    @Test
    void saveResultRejectsUnsupportedCategory()
    {
        when(resultMapper.lockTarget(PET_ID)).thenReturn(pet(USER_ID, "rabbit"));

        assertThatThrownBy(() -> mbtiService.saveResult(USER_ID, PET_ID, validResult()))
                .isInstanceOf(PetsBusinessException.class)
                .hasFieldOrPropertyWithValue("code", PetsErrorCode.MBTI_CATEGORY_UNSUPPORTED);
    }

    @Test
    void saveResultRejectsTypeCodeMismatch()
    {
        when(resultMapper.lockTarget(PET_ID)).thenReturn(pet(USER_ID, "cat"));
        when(typeMapper.selectById("1100")).thenReturn(type("1100", "SHADOW", "跟脚小尾巴"));

        MbtiModels.Result tampered = withType(validResult(), "1100", "GOGO", "永动小马达");

        assertThatThrownBy(() -> mbtiService.saveResult(USER_ID, PET_ID, tampered))
                .isInstanceOf(PetsBusinessException.class)
                .hasFieldOrPropertyWithValue("code", PetsErrorCode.MBTI_RESULT_INVALID)
                .hasMessageContaining("不一致");
    }

    @Test
    void saveResultRejectsTieWithoutTieBreaker()
    {
        when(resultMapper.lockTarget(PET_ID)).thenReturn(pet(USER_ID, "cat"));

        MbtiModels.Result tied = tieResultWithoutTieBreaker();

        assertThatThrownBy(() -> mbtiService.saveResult(USER_ID, PET_ID, tied))
                .isInstanceOf(PetsBusinessException.class)
                .hasMessageContaining("决胜题");
    }

    @Test
    void saveResultStoresCanonicalTypeNameAndUpdatesProjection()
    {
        when(resultMapper.lockTarget(PET_ID)).thenReturn(pet(USER_ID, "cat"));
        when(typeMapper.selectById("1100")).thenReturn(type("1100", "SHADOW", "跟脚小尾巴"));
        when(questionMapper.selectActiveVersion("cat")).thenReturn("v1");
        when(resultMapper.insert(any(PetMbtiResult.class))).thenAnswer(invocation -> {
            PetMbtiResult entity = invocation.getArgument(0);
            entity.setId(99L);
            return 1;
        });

        // 端上仍可能带旧文案，落库必须换成 mbti_types 里的规范名。
        MbtiModels.Result stale = withType(validResult(), "1100", "SHADOW", "小尾巴");
        ResultRecord record = mbtiService.saveResult(USER_ID, PET_ID, stale);

        assertThat(record.id()).isEqualTo("99");
        assertThat(record.petId()).isEqualTo(Long.toString(PET_ID));
        assertThat(record.userId()).isEqualTo(Long.toString(USER_ID));
        assertThat(record.categoryId()).isEqualTo("cat-1");
        assertThat(record.result().typeCode()).isEqualTo("SHADOW");
        assertThat(record.result().typeName()).isEqualTo("跟脚小尾巴");
        assertThat(record.result().bitKey()).isEqualTo("1100");
        verify(resultMapper).updateMbtiProjection(eq(PET_ID), eq("SHADOW"), eq("1100"), any(), eq(USER_ID));
    }

    @Test
    void validateResultAcceptsTieWithTieBreakerAnswer()
    {
        MbtiModels.Result tied = tieResultWithTieBreaker();

        mbtiService.validateResult(tied);
    }

    @Test
    void validateResultRejectsBitKeyMismatch()
    {
        MbtiModels.Result wrong = withType(validResult(), "1101", "SHADOW", "跟脚小尾巴");

        assertThatThrownBy(() -> mbtiService.validateResult(wrong))
                .isInstanceOf(PetsBusinessException.class)
                .hasMessageContaining("类型位与四维结论不一致");
    }

    @Test
    void validateResultRejectsPercentageMismatch()
    {
        MbtiModels.Result bad = new MbtiModels.Result(
                "1100", "SHADOW", "跟脚小尾巴", validScores(), percentages(50), dimensions(),
                List.of(), snapshot(), answerList());

        assertThatThrownBy(() -> mbtiService.validateResult(bad))
                .isInstanceOf(PetsBusinessException.class)
                .hasMessageContaining("百分比与得分不一致");
    }

    private PetMbtiTarget pet(long adminUserId, String categoryL1Id)
    {
        PetMbtiTarget target = new PetMbtiTarget();
        target.setId(PET_ID);
        target.setAdminUserId(adminUserId);
        target.setCategoryL1Id(categoryL1Id);
        target.setCategoryId("cat-1");
        target.setCategoryNameSnapshot("狸花猫");
        target.setVisibility("public");
        target.setStatus("normal");
        return target;
    }

    private MbtiType type(String bitKey, String typeCode, String typeName)
    {
        MbtiType type = new MbtiType();
        type.setBitKey(bitKey);
        type.setTypeCode(typeCode);
        type.setTypeName(typeName);
        type.setPortrait("画像");
        type.setTags("[\"标签\"]");
        type.setAdvice("建议");
        type.setVersion("v1");
        type.setEnabled(true);
        type.setSortOrder(1);
        return type;
    }

    private MbtiQuestion questionRow(String id, String dimension, boolean tieBreaker, String version, String options)
    {
        MbtiQuestion row = new MbtiQuestion();
        row.setId(id);
        row.setSpecies("cat");
        row.setDimension(dimension);
        row.setQuestion("题干 " + id);
        row.setOptions(options);
        row.setIsTiebreaker(tieBreaker);
        row.setEnabled(true);
        row.setVersion(version);
        row.setSortOrder(1);
        return row;
    }

    /** 1100：E 高、A 高、B 低、N 低，各维 4 题无平局。 */
    private MbtiModels.Result validResult()
    {
        return new MbtiModels.Result(
                "1100", "SHADOW", "跟脚小尾巴",
                validScores(), percentages(0), dimensions(),
                List.of(), snapshot(), answerList());
    }

    private MbtiModels.Result withType(MbtiModels.Result source, String bitKey, String typeCode, String typeName)
    {
        return new MbtiModels.Result(
                bitKey, typeCode, typeName, source.scores(), source.percentages(), source.dimensions(),
                source.tieBreaks(), source.questionSnapshot(), source.answers());
    }

    /** E 维 2:2 平局但没有任何决胜题，属于必须拒绝的数据。 */
    private MbtiModels.Result tieResultWithoutTieBreaker()
    {
        Map<String, MbtiModels.PoleScore> scores = new LinkedHashMap<>(validScores());
        scores.put("E", new MbtiModels.PoleScore(2, 2));
        Map<String, MbtiModels.PoleScore> percents = new LinkedHashMap<>(percentages(0));
        percents.put("E", new MbtiModels.PoleScore(50, 50));
        Map<String, MbtiModels.DimensionSelection> selections = new LinkedHashMap<>(dimensions());
        selections.put("E", new MbtiModels.DimensionSelection("精力", "活跃", "安静", "high", "活跃"));
        return new MbtiModels.Result(
                "0100", "PILLOW", "人形抱枕", scores, percents, selections,
                List.of(), snapshot(), answerList());
    }

    /** E 维 2:2 平局并由决胜题定成 high，总体 0100。 */
    private MbtiModels.Result tieResultWithTieBreaker()
    {
        Map<String, MbtiModels.PoleScore> scores = new LinkedHashMap<>(validScores());
        scores.put("E", new MbtiModels.PoleScore(2, 2));
        Map<String, MbtiModels.PoleScore> percents = new LinkedHashMap<>(percentages(0));
        percents.put("E", new MbtiModels.PoleScore(50, 50));
        Map<String, MbtiModels.DimensionSelection> selections = new LinkedHashMap<>(dimensions());
        selections.put("E", new MbtiModels.DimensionSelection("精力", "活跃", "安静", "high", "活跃"));
        MbtiModels.TieBreak tieBreak = new MbtiModels.TieBreak(
                "E", "EC0", "逗猫棒连续玩 30 秒后，它还想继续吗", "high", "还想继续");
        List<MbtiModels.Answer> answers = new ArrayList<>(answerList());
        answers.add(new MbtiModels.Answer("EC0", "E", "逗猫棒连续玩 30 秒后，它还想继续吗", "high", "还想继续", true));
        return new MbtiModels.Result(
                "1100", "SHADOW", "跟脚小尾巴", scores, percents, selections,
                List.of(tieBreak), snapshot(), answers);
    }

    private Map<String, MbtiModels.PoleScore> validScores()
    {
        Map<String, MbtiModels.PoleScore> scores = new LinkedHashMap<>();
        scores.put("E", new MbtiModels.PoleScore(4, 0));
        scores.put("A", new MbtiModels.PoleScore(4, 0));
        scores.put("B", new MbtiModels.PoleScore(0, 4));
        scores.put("N", new MbtiModels.PoleScore(0, 4));
        return scores;
    }

    private Map<String, MbtiModels.PoleScore> percentages(int offset)
    {
        Map<String, MbtiModels.PoleScore> percents = new LinkedHashMap<>();
        percents.put("E", score(100 - offset, offset));
        percents.put("A", score(100 - offset, offset));
        percents.put("B", score(offset, 100 - offset));
        percents.put("N", score(offset, 100 - offset));
        return percents;
    }

    private MbtiModels.PoleScore score(int high, int low)
    {
        return new MbtiModels.PoleScore(high, low);
    }

    private Map<String, MbtiModels.DimensionSelection> dimensions()
    {
        Map<String, MbtiModels.DimensionSelection> dimensions = new LinkedHashMap<>();
        dimensions.put("E", new MbtiModels.DimensionSelection("精力", "活跃", "安静", "high", "活跃"));
        dimensions.put("A", new MbtiModels.DimensionSelection("依恋", "粘人", "独立", "high", "粘人"));
        dimensions.put("B", new MbtiModels.DimensionSelection("胆量", "胆大", "胆小", "low", "胆小"));
        dimensions.put("N", new MbtiModels.DimensionSelection("情绪", "敏感", "稳定", "low", "稳定"));
        return dimensions;
    }

    /** 每维 4 道基础题的题目快照。 */
    private List<MbtiModels.Question> snapshot()
    {
        List<MbtiModels.Question> questions = new ArrayList<>();
        for (String dimension : List.of("E", "A", "B", "N"))
        {
            for (int index = 1; index <= 4; index++)
            {
                questions.add(new MbtiModels.Question(
                        dimension + "C" + index, "cat", dimension, "题干",
                        List.of(new MbtiModels.QuestionOption("a", "high", "选项A"),
                                new MbtiModels.QuestionOption("b", "low", "选项B")),
                        false, true, "v1", index));
            }
        }
        return questions;
    }

    /** 每维 4 道基础题，共 16 条作答。 */
    private List<MbtiModels.Answer> answerList()
    {
        List<MbtiModels.Answer> answers = new ArrayList<>();
        Map<String, Integer> perDimension = Map.of("E", 4, "A", 4, "B", 4, "N", 4);
        perDimension.forEach((dimension, count) -> {
            for (int index = 1; index <= count; index++)
            {
                answers.add(new MbtiModels.Answer(
                        dimension + "C" + index, dimension, "题干", index <= count / 2 ? "high" : "low", "选项", false));
            }
        });
        return answers;
    }
}
