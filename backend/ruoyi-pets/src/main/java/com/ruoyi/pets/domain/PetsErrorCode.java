package com.ruoyi.pets.domain;

public final class PetsErrorCode
{
    public static final int INVALID_ARGUMENT = 1001;
    public static final int RATE_LIMITED = 1004;
    public static final int UNAUTHORIZED = 1101;
    public static final int FORBIDDEN = 1201;
    public static final int POST_NOT_FOUND = 2002;
    public static final int CONTENT_STATE_CONFLICT = 2003;
    public static final int INVALID_MEDIA = 2004;
    public static final int CONTENT_UNAVAILABLE = 2005;
    public static final int INVALID_REPORT = 2006;
    public static final int VOTE_NOT_FOUND = 3001;
    public static final int VOTE_CLOSED = 3002;
    public static final int VOTE_ALREADY_SUBMITTED = 3003;
    public static final int INVALID_VOTE_OPTION = 3004;
    public static final int INVALID_VOTE_REASON = 3005;
    public static final int PET_NOT_FOUND = 4001;
    public static final int PET_LIMIT_REACHED = 4002;
    public static final int NOT_PET_OWNER = 4003;
    public static final int MBTI_RESULT_INVALID = 4004;
    public static final int MBTI_CATEGORY_UNSUPPORTED = 4005;
    public static final int MBTI_CONTENT_UNAVAILABLE = 4006;
    public static final int INVALID_AVATAR_CONFIG = 5001;
    public static final int AVATAR_RENDER_UNAVAILABLE = 5002;
    public static final int INTERNAL_ERROR = 5000;

    private PetsErrorCode()
    {
    }
}
