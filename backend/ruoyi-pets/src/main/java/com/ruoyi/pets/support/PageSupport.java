package com.ruoyi.pets.support;

public final class PageSupport
{
    public static final int DEFAULT_LIMIT = 20;
    public static final int MAX_LIMIT = 50;

    private PageSupport()
    {
    }

    public static int normalizeLimit(Integer limit)
    {
        if (limit == null)
        {
            return DEFAULT_LIMIT;
        }
        return Math.max(1, Math.min(MAX_LIMIT, limit));
    }
}
