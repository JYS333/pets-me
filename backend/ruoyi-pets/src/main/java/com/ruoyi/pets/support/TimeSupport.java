package com.ruoyi.pets.support;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;

public final class TimeSupport
{
    public static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");

    private TimeSupport()
    {
    }

    public static OffsetDateTime toOffsetDateTime(LocalDateTime value)
    {
        return value == null ? null : value.atZone(ZONE).toOffsetDateTime();
    }
}
