package com.ruoyi.pets.domain.result;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.ruoyi.pets.domain.mbti.MbtiModels;
import java.time.OffsetDateTime;
import java.util.List;

/**
 * 分类树与性格测试响应结构（契约 §5.7、§4.18–4.20、§5.35–5.37）。
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public final class MbtiResponses
{
    private MbtiResponses()
    {
    }

    /**
     * 二级分类。
     *
     * @param enabled 停用分类也返回，由端上过滤，便于后台统一维护
     */
    public record CategorySecondLevel(
            String id,
            String parentId,
            int level,
            String code,
            String name,
            List<String> aliases,
            boolean enabled,
            int sortOrder)
    {
    }

    public record CategoryFirstLevel(
            String id,
            String code,
            String name,
            List<String> aliases,
            boolean enabled,
            int sortOrder,
            List<CategorySecondLevel> children)
    {
    }

    /** 宠物性格摘要，供宠物列表和详情展示最新结果。 */
    public record PetMbtiSummary(
            String bitKey,
            String typeCode,
            String typeName,
            OffsetDateTime testedAt)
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
