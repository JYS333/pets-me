package com.ruoyi.pets.service.mbti;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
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
import com.ruoyi.pets.support.TimeSupport;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 宠物性格测试（MBTI）业务。
 *
 * <p>职责边界（见共享开发方案 §5.8 与《宠物MBTI-题库与计分规则.md》）：</p>
 * <ul>
 *   <li>题库按物种下发，内容来自 mbti_questions，不在代码里写死任何题目；</li>
 *   <li>结果由端上计算，服务端做结构、位键、得分和决胜题的一致性校验，</li>
 *   <li>类型词与类型名以 mbti_types 为准，端上传的文案只用于交叉校验；</li>
 *   <li>写入结果快照与 pets.mbti_* 投影必须在同一事务内。</li>
 * </ul>
 */
@Service
public class MbtiService
{
    private static final Logger LOG = LoggerFactory.getLogger(MbtiService.class);

    /** 现在只支持猫、狗两个一级分类，与契约 §5.35 和题库 species 约束一致。 */
    private static final List<String> SUPPORTED_L1 = List.of("cat", "dog");
    /** 维度顺序固定 E/A/B/N，直接决定 bitKey 的位序。 */
    private static final List<String> DIMENSIONS = List.of("E", "A", "B", "N");
    private static final int QUESTIONS_PER_DIMENSION = 4;
    private static final int SCORE_STEP_PERCENT = 25;
    private static final Pattern BIT_KEY = Pattern.compile("^[01]{4}$");
    private static final String HIGH = "high";
    private static final String LOW = "low";

    private static final TypeReference<List<MbtiModels.QuestionOption>> OPTION_TYPE = new TypeReference<>()
    {
    };
    private static final TypeReference<MbtiModels.Result> RESULT_TYPE = new TypeReference<>()
    {
    };

    private final MbtiQuestionMapper questionMapper;
    private final MbtiTypeMapper typeMapper;
    private final PetMbtiResultMapper resultMapper;
    private final ObjectMapper objectMapper;

    public MbtiService(
            MbtiQuestionMapper questionMapper,
            MbtiTypeMapper typeMapper,
            PetMbtiResultMapper resultMapper,
            ObjectMapper objectMapper)
    {
        this.questionMapper = questionMapper;
        this.typeMapper = typeMapper;
        this.resultMapper = resultMapper;
        this.objectMapper = objectMapper;
    }

    /**
     * 下发指定物种的题库。
     *
     * @param species cat 或 dog
     */
    public List<MbtiModels.Question> listQuestions(String species)
    {
        String normalized = normalizeSpecies(species);
        if (normalized == null)
        {
            throw invalid("性格测试只支持猫、狗两种宠物");
        }

        String version = questionMapper.selectActiveVersion(normalized);
        if (version == null)
        {
            throw new PetsBusinessException(
                    PetsErrorCode.MBTI_CONTENT_UNAVAILABLE, "性格测试题库暂不可用");
        }

        List<MbtiQuestion> rows = questionMapper.selectList(new LambdaQueryWrapper<MbtiQuestion>()
                .eq(MbtiQuestion::getSpecies, normalized)
                .eq(MbtiQuestion::getVersion, version)
                .eq(MbtiQuestion::getEnabled, true)
                .orderByAsc(MbtiQuestion::getSortOrder)
                .orderByAsc(MbtiQuestion::getId));

        List<MbtiModels.Question> questions = new ArrayList<>(rows.size());
        for (MbtiQuestion row : rows)
        {
            List<MbtiModels.QuestionOption> options = readOptions(row);
            if (options.size() != 2)
            {
                LOG.warn("题库题目 {} 的选项不是两项，已跳过下发", row.getId());
                continue;
            }
            questions.add(new MbtiModels.Question(
                    row.getId(),
                    row.getSpecies(),
                    row.getDimension(),
                    row.getQuestion(),
                    options,
                    Boolean.TRUE.equals(row.getIsTiebreaker()),
                    Boolean.TRUE.equals(row.getEnabled()),
                    row.getVersion(),
                    row.getSortOrder()));
        }
        if (questions.isEmpty())
        {
            throw new PetsBusinessException(
                    PetsErrorCode.MBTI_CONTENT_UNAVAILABLE, "性格测试题库暂不可用");
        }
        return questions;
    }

    /**
     * 保存一次测试结果，并回写宠物的最新结果投影。
     *
     * @param userId 当前登录用户，必须是被测宠物的主管理员
     * @param petId  宠物 ID
     * @param result 端上计算的完整结果
     */
    @Transactional
    public ResultRecord saveResult(long userId, long petId, MbtiModels.Result result)
    {
        PetMbtiTarget pet = resultMapper.lockTarget(petId);
        if (pet == null || !"normal".equals(pet.getStatus()))
        {
            throw new PetsBusinessException(PetsErrorCode.PET_NOT_FOUND, "宠物不存在");
        }
        if (!Long.valueOf(userId).equals(pet.getAdminUserId()))
        {
            throw new PetsBusinessException(PetsErrorCode.NOT_PET_OWNER, "只能为自己的宠物测试");
        }
        if (normalizeSpecies(pet.getCategoryL1Id()) == null)
        {
            throw new PetsBusinessException(
                    PetsErrorCode.MBTI_CATEGORY_UNSUPPORTED, "当前宠物分类暂不支持性格测试");
        }

        validateResult(result);

        MbtiType type = typeMapper.selectById(result.bitKey());
        if (type == null || !Boolean.TRUE.equals(type.getEnabled()))
        {
            throw new PetsBusinessException(PetsErrorCode.MBTI_RESULT_INVALID, "性格类型不存在或已停用");
        }
        if (!type.getTypeCode().equals(result.typeCode()))
        {
            throw new PetsBusinessException(PetsErrorCode.MBTI_RESULT_INVALID, "性格类型与类型位不一致");
        }

        String testVersion = questionMapper.selectActiveVersion(pet.getCategoryL1Id());
        if (testVersion == null)
        {
            throw new PetsBusinessException(
                    PetsErrorCode.MBTI_CONTENT_UNAVAILABLE, "性格测试题库暂不可用");
        }

        // 类型中文名一律以库里为准，端上传的旧文案不落库，避免历史记录出现两套名字。
        MbtiModels.Result canonical = new MbtiModels.Result(
                result.bitKey(),
                type.getTypeCode(),
                type.getTypeName(),
                result.scores(),
                result.percentages(),
                result.dimensions(),
                result.tieBreaks(),
                result.questionSnapshot(),
                result.answers());

        LocalDateTime now = LocalDateTime.now();
        PetMbtiResult entity = new PetMbtiResult();
        entity.setPetId(petId);
        entity.setUserId(userId);
        entity.setCategoryId(pet.getCategoryId());
        entity.setBitKey(result.bitKey());
        entity.setTypeCode(type.getTypeCode());
        entity.setTypeName(type.getTypeName());
        entity.setTestVersion(testVersion);
        entity.setResultJson(writeJson(canonical));
        entity.setCreatedBy(userId);
        entity.setUpdatedBy(userId);
        entity.setCreatedAt(now);
        entity.setUpdatedAt(now);
        resultMapper.insert(entity);

        resultMapper.updateMbtiProjection(petId, type.getTypeCode(), result.bitKey(), now, userId);

        return toRecord(entity);
    }

    /**
     * 历史测试结果，按时间倒序。
     *
     * <p>私密主页只允许主管理员查看；公开主页任何登录用户都可查看，与宠物详情一致。</p>
     */
    public List<ResultRecord> listResults(long userId, long petId)
    {
        PetMbtiTarget pet = resultMapper.selectTarget(petId);
        if (pet == null || !"normal".equals(pet.getStatus()))
        {
            throw new PetsBusinessException(PetsErrorCode.PET_NOT_FOUND, "宠物不存在");
        }
        boolean owner = Long.valueOf(userId).equals(pet.getAdminUserId());
        if (!owner && "private".equals(pet.getVisibility()))
        {
            throw new PetsBusinessException(PetsErrorCode.PET_NOT_FOUND, "宠物不存在");
        }

        return resultMapper.selectList(new LambdaQueryWrapper<PetMbtiResult>()
                        .eq(PetMbtiResult::getPetId, petId)
                        .orderByDesc(PetMbtiResult::getCreatedAt)
                        .orderByDesc(PetMbtiResult::getId))
                .stream()
                .map(this::toRecord)
                .toList();
    }

    /**
     * 结果结构与计分一致性校验。
     *
     * <p>服务端不复算题目，但必须保证：四维得分各 4 题、百分比与得分对齐、
     * 位键与得分（或决胜题结论）一致、平局必须带决胜题作答、非平局不得带决胜题。</p>
     */
    void validateResult(MbtiModels.Result result)
    {
        if (result == null)
        {
            throw invalid("测试结果不能为空");
        }
        String bitKey = result.bitKey();
        if (bitKey == null || !BIT_KEY.matcher(bitKey).matches())
        {
            throw invalid("类型位不合法");
        }
        requireText(result.typeCode(), "类型词不能为空");
        requireText(result.typeName(), "类型名不能为空");

        Map<String, MbtiModels.PoleScore> scores = requireDimensionMap(result.scores(), "四维得分不完整");
        Map<String, MbtiModels.PoleScore> percentages =
                requireDimensionMap(result.percentages(), "四维百分比不完整");
        Map<String, MbtiModels.DimensionSelection> dimensions =
                requireDimensionMap(result.dimensions(), "四维结论不完整");
        Map<String, MbtiModels.TieBreak> tieBreaks = indexTieBreaks(result.tieBreaks());

        Map<String, Integer> baseAnswerCounts = countBaseAnswers(result.answers());

        StringBuilder computedBitKey = new StringBuilder(DIMENSIONS.size());
        for (String dimension : DIMENSIONS)
        {
            MbtiModels.PoleScore score = scores.get(dimension);
            if (score == null || score.high() < 0 || score.low() < 0)
            {
                throw invalid("维度 " + dimension + " 得分不合法");
            }
            if (score.high() + score.low() != QUESTIONS_PER_DIMENSION)
            {
                throw invalid("维度 " + dimension + " 需由 4 道基础题得出结论");
            }

            MbtiModels.PoleScore percentage = percentages.get(dimension);
            if (percentage == null || percentage.high() < 0 || percentage.low() < 0
                    || percentage.high() + percentage.low() != 100)
            {
                throw invalid("维度 " + dimension + " 百分比不合法");
            }
            if (percentage.high() != score.high() * SCORE_STEP_PERCENT
                    || percentage.low() != score.low() * SCORE_STEP_PERCENT)
            {
                throw invalid("维度 " + dimension + " 百分比与得分不一致");
            }

            MbtiModels.DimensionSelection selection = dimensions.get(dimension);
            String selectedPole = selection == null ? null : selection.selectedPole();
            if (!HIGH.equals(selectedPole) && !LOW.equals(selectedPole))
            {
                throw invalid("维度 " + dimension + " 结论极向不合法");
            }

            MbtiModels.TieBreak tieBreak = tieBreaks.get(dimension);
            String expectedPole;
            if (score.high() > score.low())
            {
                expectedPole = HIGH;
            }
            else if (score.low() > score.high())
            {
                expectedPole = LOW;
            }
            else
            {
                if (tieBreak == null)
                {
                    throw invalid("维度 " + dimension + " 平局时必须提交决胜题结果");
                }
                expectedPole = tieBreak.selectedPole();
                if (!HIGH.equals(expectedPole) && !LOW.equals(expectedPole))
                {
                    throw invalid("维度 " + dimension + " 决胜题极向不合法");
                }
            }
            if (!expectedPole.equals(selectedPole))
            {
                throw invalid("维度 " + dimension + " 结论与得分不一致");
            }
            computedBitKey.append(HIGH.equals(expectedPole) ? '1' : '0');

            if (baseAnswerCounts.getOrDefault(dimension, 0) != QUESTIONS_PER_DIMENSION)
            {
                throw invalid("维度 " + dimension + " 必须提交 4 道基础题作答");
            }
        }

        if (!computedBitKey.toString().equals(bitKey))
        {
            throw invalid("类型位与四维结论不一致");
        }
        if (result.questionSnapshot() == null || result.questionSnapshot().isEmpty())
        {
            // 题目快照是结果可审计的唯一依据，契约 §4.20 标为必填。
            throw invalid("题目快照不能为空");
        }
        validateTieBreakAnswers(result, scores, tieBreaks);
    }

    private void validateTieBreakAnswers(
            MbtiModels.Result result,
            Map<String, MbtiModels.PoleScore> scores,
            Map<String, MbtiModels.TieBreak> tieBreaks)
    {
        List<MbtiModels.Answer> answers = result.answers() == null ? List.of() : result.answers();
        for (MbtiModels.TieBreak tieBreak : tieBreaks.values())
        {
            String dimension = tieBreak.dimension();
            MbtiModels.PoleScore score = scores.get(dimension);
            if (score.high() != score.low())
            {
                throw invalid("维度 " + dimension + " 未平局，不应提交决胜题");
            }
            String questionId = requireText(tieBreak.questionId(), "决胜题 ID 不能为空");
            boolean answered = answers.stream()
                    .anyMatch(answer -> answer != null
                            && answer.isTiebreaker()
                            && dimension.equals(normalizeDimension(answer.dimension()))
                            && questionId.equals(answer.questionId())
                            && tieBreak.selectedPole().equals(answer.pole()));
            if (!answered)
            {
                throw invalid("维度 " + dimension + " 缺少决胜题作答");
            }
        }
    }

    private Map<String, MbtiModels.TieBreak> indexTieBreaks(List<MbtiModels.TieBreak> tieBreaks)
    {
        Map<String, MbtiModels.TieBreak> indexed = new LinkedHashMap<>();
        if (tieBreaks == null)
        {
            return indexed;
        }
        for (MbtiModels.TieBreak tieBreak : tieBreaks)
        {
            if (tieBreak == null)
            {
                continue;
            }
            String dimension = normalizeDimension(tieBreak.dimension());
            if (dimension == null)
            {
                throw invalid("决胜题维度不合法");
            }
            if (indexed.put(dimension, tieBreak) != null)
            {
                throw invalid("维度 " + dimension + " 重复提交了决胜题");
            }
        }
        return indexed;
    }

    private Map<String, Integer> countBaseAnswers(List<MbtiModels.Answer> answers)
    {
        Map<String, Integer> counts = new HashMap<>();
        if (answers == null)
        {
            return counts;
        }
        Set<String> questionIds = new HashSet<>();
        for (MbtiModels.Answer answer : answers)
        {
            if (answer == null)
            {
                throw invalid("答案不能为空");
            }
            String dimension = normalizeDimension(answer.dimension());
            if (dimension == null)
            {
                throw invalid("答案维度不合法");
            }
            requireText(answer.questionId(), "答案题目 ID 不能为空");
            String pole = answer.pole();
            if (answer.isTiebreaker())
            {
                if (!HIGH.equals(pole) && !LOW.equals(pole))
                {
                    throw invalid("决胜题答案极向不合法");
                }
                continue;
            }
            if (!HIGH.equals(pole) && !LOW.equals(pole))
            {
                throw invalid("答案极向不合法");
            }
            if (!questionIds.add(answer.questionId()))
            {
                throw invalid("同一道题重复作答");
            }
            counts.merge(dimension, 1, Integer::sum);
        }
        return counts;
    }

    private <T> Map<String, T> requireDimensionMap(Map<String, T> values, String message)
    {
        if (values == null || values.size() != DIMENSIONS.size())
        {
            throw invalid(message);
        }
        Map<String, T> normalized = new LinkedHashMap<>();
        for (Map.Entry<String, T> entry : values.entrySet())
        {
            String dimension = normalizeDimension(entry.getKey());
            if (dimension == null)
            {
                throw invalid(message);
            }
            normalized.put(dimension, entry.getValue());
        }
        if (!normalized.keySet().containsAll(DIMENSIONS))
        {
            throw invalid(message);
        }
        return normalized;
    }

    private List<MbtiModels.QuestionOption> readOptions(MbtiQuestion row)
    {
        if (row.getOptions() == null || row.getOptions().isBlank())
        {
            return List.of();
        }
        try
        {
            List<MbtiModels.QuestionOption> options = objectMapper.readValue(row.getOptions(), OPTION_TYPE);
            return options == null ? List.of() : options;
        }
        catch (JsonProcessingException e)
        {
            LOG.warn("题库题目 {} 的选项不是合法 JSON，已跳过下发", row.getId());
            return List.of();
        }
    }

    private ResultRecord toRecord(PetMbtiResult entity)
    {
        return new ResultRecord(
                Long.toString(entity.getId()),
                Long.toString(entity.getUserId()),
                Long.toString(entity.getPetId()),
                entity.getCategoryId(),
                readResult(entity),
                TimeSupport.toOffsetDateTime(entity.getCreatedAt()));
    }

    private MbtiModels.Result readResult(PetMbtiResult entity)
    {
        if (entity.getResultJson() == null || entity.getResultJson().isBlank())
        {
            return null;
        }
        try
        {
            return objectMapper.readValue(entity.getResultJson(), RESULT_TYPE);
        }
        catch (JsonProcessingException e)
        {
            LOG.warn("性格测试结果 {} 快照无法解析，已返回空结果", entity.getId());
            return null;
        }
    }

    private String writeJson(MbtiModels.Result result)
    {
        try
        {
            return objectMapper.writeValueAsString(result);
        }
        catch (JsonProcessingException e)
        {
            throw new PetsBusinessException(PetsErrorCode.MBTI_RESULT_INVALID, "测试结果无法序列化", e);
        }
    }

    private String normalizeSpecies(String species)
    {
        if (species == null)
        {
            return null;
        }
        String normalized = species.trim().toLowerCase(Locale.ROOT);
        return SUPPORTED_L1.contains(normalized) ? normalized : null;
    }

    private String normalizeDimension(String dimension)
    {
        if (dimension == null)
        {
            return null;
        }
        String normalized = dimension.trim().toUpperCase(Locale.ROOT);
        return DIMENSIONS.contains(normalized) ? normalized : null;
    }

    private String requireText(String value, String message)
    {
        if (value == null || value.isBlank())
        {
            throw invalid(message);
        }
        return value.trim();
    }

    private PetsBusinessException invalid(String message)
    {
        return new PetsBusinessException(PetsErrorCode.MBTI_RESULT_INVALID, message);
    }
}
