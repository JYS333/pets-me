package com.ruoyi.pets.domain.command;

import com.ruoyi.pets.domain.mbti.MbtiModels;
import jakarta.validation.constraints.NotNull;

/**
 * 性格测试请求体。
 */
public final class MbtiCommands
{
    private MbtiCommands()
    {
    }

    /**
     * 保存测试结果。
     *
     * <p>结果内部字段的完整性、位键与得分一致性在 Service 中校验：这些规则跨字段，
     * 单字段约束表达不了，也不应把业务规则散落在 DTO 上。</p>
     *
     * @param result 完整计算结果
     */
    public record SaveMbtiResultCommand(@NotNull MbtiModels.Result result)
    {
    }
}
