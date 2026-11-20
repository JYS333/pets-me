package com.ruoyi.pets.domain;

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

    private PetCareTypes()
    {
    }
}
