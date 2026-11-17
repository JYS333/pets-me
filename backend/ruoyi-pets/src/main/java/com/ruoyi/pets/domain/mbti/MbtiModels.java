package com.ruoyi.pets.domain.mbti;

import java.util.List;
import java.util.Map;

/**
 * 性格测试跨端数据结构（请求与响应共用同一形状，避免两套定义漂移）。
 *
 * <p>字段命名与根目录契约 §4.19 / §4.20 保持一致，小程序侧为 camelCase。</p>
 */
public final class MbtiModels
{
    private MbtiModels()
    {
    }

    /** 题目选项。key=a|b，pole=high|low。 */
    public record QuestionOption(String key, String pole, String text)
    {
    }

    /** 题库题目；version 和 sortOrder 用于后台维护，端上可忽略。 */
    public record Question(
            String id,
            String species,
            String dimension,
            String question,
            List<QuestionOption> options,
            boolean isTiebreaker,
            boolean enabled,
            String version,
            Integer sortOrder)
    {
    }

    /** 单维两极得分。 */
    public record PoleScore(int high, int low)
    {
    }

    /** 单维展示信息。 */
    public record DimensionSelection(
            String label,
            String highLabel,
            String lowLabel,
            String selectedPole,
            String selectedLabel)
    {
    }

    /** 平局决胜记录。 */
    public record TieBreak(
            String dimension,
            String questionId,
            String question,
            String selectedPole,
            String selectedText)
    {
    }

    /** 单题作答记录。 */
    public record Answer(
            String questionId,
            String dimension,
            String question,
            String pole,
            String selectedText,
            boolean isTiebreaker)
    {
    }

    /** 完整计算结果，对应契约 MbtiResult。 */
    public record Result(
            String bitKey,
            String typeCode,
            String typeName,
            Map<String, PoleScore> scores,
            Map<String, PoleScore> percentages,
            Map<String, DimensionSelection> dimensions,
            List<TieBreak> tieBreaks,
            List<Question> questionSnapshot,
            List<Answer> answers)
    {
    }
}
