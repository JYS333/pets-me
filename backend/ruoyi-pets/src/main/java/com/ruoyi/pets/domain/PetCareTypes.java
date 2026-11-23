package com.ruoyi.pets.domain;

import java.util.Map;
import java.util.Set;

/**
 * 健康记录允许的业务类型。
 *
 * <p>请求校验、Service 校验和数据库约束必须保持同一组值；新增类型时同步更新
 * `pets_care_type` 字典与管理端映射。</p>
 */
public final class PetCareTypes
{
    public static final String VALIDATION_REGEX =
            "vaccine|deworm|neuter|checkup|visit|grooming|medication|other-treatment";

    public static final Set<String> SUPPORTED = Set.of(
            "vaccine",
            "deworm",
            "neuter",
            "checkup",
            "visit",
            "grooming",
            "medication",
            "other-treatment");

    /**
     * 后端自用展示名（站内信、日志等无法读取字典的场景）。
     *
     * <p>管理端页面展示仍以 `pets_care_type` 字典为准；这里只保证后端文案不会因新增类型而写错。</p>
     */
    private static final Map<String, String> LABELS = Map.of(
            "vaccine", "疫苗",
            "deworm", "驱虫",
            "neuter", "绝育",
            "checkup", "体检",
            "visit", "就诊",
            "grooming", "洗护",
            "medication", "用药",
            "other-treatment", "其他治疗");

    private PetCareTypes()
    {
    }

    /** 取类型展示名；未知类型原样返回，避免日志/消息里出现空串。 */
    public static String labelOf(String type)
    {
        if (type == null || type.isBlank())
        {
            return "";
        }
        return LABELS.getOrDefault(type, type);
    }
}
