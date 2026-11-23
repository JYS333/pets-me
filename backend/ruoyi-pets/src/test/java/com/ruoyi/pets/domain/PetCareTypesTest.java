package com.ruoyi.pets.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

class PetCareTypesTest
{
    private static final Pattern VALIDATION_PATTERN =
            Pattern.compile(PetCareTypes.VALIDATION_REGEX);

    @Test
    void shouldKeepValidationRegexAndSupportedTypesInSync()
    {
        assertThat(PetCareTypes.SUPPORTED)
                .containsExactlyInAnyOrder(
                        "vaccine",
                        "deworm",
                        "neuter",
                        "checkup",
                        "visit",
                        "grooming",
                        "medication",
                        "other-treatment");
        assertThat(PetCareTypes.SUPPORTED)
                .allMatch(value -> VALIDATION_PATTERN.matcher(value).matches());
    }

    @Test
    void shouldRejectUnknownCareType()
    {
        assertThat(VALIDATION_PATTERN.matcher("bath").matches()).isFalse();
        assertThat(PetCareTypes.SUPPORTED).doesNotContain("bath");
    }

    @Test
    void shouldProvideLabelForEverySupportedType()
    {
        // 站内信/任务提醒的文案依赖这些展示名，缺失会把类型写成别的名字。
        // 每种受支持类型的展示名都必须是非空且不等于原始值（否则说明没有登记 label）。
        assertThat(PetCareTypes.SUPPORTED)
                .allMatch(type -> !PetCareTypes.labelOf(type).isBlank()
                        && !PetCareTypes.labelOf(type).equals(type));
        assertThat(PetCareTypes.labelOf("grooming")).isEqualTo("洗护");
        assertThat(PetCareTypes.labelOf("other-treatment")).isEqualTo("其他治疗");
        assertThat(PetCareTypes.labelOf(null)).isEmpty();
        assertThat(PetCareTypes.labelOf("not-a-type")).isEqualTo("not-a-type");
    }
}
