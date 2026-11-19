package com.ruoyi.pets.domain.result;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.ruoyi.pets.domain.mbti.MbtiModels;
import java.time.OffsetDateTime;

/**
 * 性格测试响应结构（契约 §5.35–5.37）。
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public final class MbtiResponses
{
    private MbtiResponses()
    {
    }

    /** 一条历史测试记录，对应契约 MbtiResultRecord。 */
    public record ResultRecord(
            String id,
            String userId,
            String petId,
            String categoryId,
            MbtiModels.Result result,
            OffsetDateTime createdAt)
    {
    }
}
