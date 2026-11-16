package com.ruoyi.pets.support;

import com.ruoyi.pets.domain.PetsErrorCode;
import com.ruoyi.pets.exception.PetsBusinessException;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

public final class CursorCodec
{
    private CursorCodec()
    {
    }

    public static String encode(double score, long id)
    {
        String raw = Double.toString(score) + "|" + id;
        return Base64.getUrlEncoder().withoutPadding()
                .encodeToString(raw.getBytes(StandardCharsets.UTF_8));
    }

    public static Cursor decode(String value)
    {
        if (value == null || value.isBlank())
        {
            return null;
        }
        try
        {
            String raw = new String(
                    Base64.getUrlDecoder().decode(value), StandardCharsets.UTF_8);
            int separator = raw.lastIndexOf('|');
            if (separator <= 0)
            {
                throw new IllegalArgumentException("cursor format");
            }
            double score = Double.parseDouble(raw.substring(0, separator));
            long id = Long.parseLong(raw.substring(separator + 1));
            if (!Double.isFinite(score) || id <= 0)
            {
                throw new IllegalArgumentException("cursor value");
            }
            return new Cursor(score, id);
        }
        catch (IllegalArgumentException e)
        {
            throw new PetsBusinessException(PetsErrorCode.INVALID_ARGUMENT, "分页游标无效");
        }
    }

    public record Cursor(double score, long id)
    {
    }
}
