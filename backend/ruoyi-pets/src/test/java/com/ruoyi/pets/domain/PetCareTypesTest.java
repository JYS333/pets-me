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
}
