package com.ruoyi.pets.domain;

public final class PetsErrorCode
{
    public static final int INVALID_ARGUMENT = 1001;
    public static final int RATE_LIMITED = 1004;
    /** 主题键未登记或当前未开放（契约 §5.4.1 的 INVALID_THEME_PRESET）。 */
    public static final int INVALID_THEME_PRESET = 1005;
    public static final int UNAUTHORIZED = 1101;
    public static final int FORBIDDEN = 1201;
    public static final int POST_NOT_FOUND = 2002;
    public static final int CONTENT_STATE_CONFLICT = 2003;
    public static final int INVALID_MEDIA = 2004;
    public static final int CONTENT_UNAVAILABLE = 2005;
    public static final int INVALID_REPORT = 2006;
    public static final int CONTENT_REVIEW_STATE_INVALID = 2007;
    /** 协议不存在或已停用（契约 §5.41 的 POLICY_NOT_FOUND）。 */
    public static final int POLICY_NOT_FOUND = 2008;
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
    public static final int PET_MEMBER_LIMIT_REACHED = 4007;
    public static final int ADMIN_CANNOT_LEAVE = 4008;
    public static final int TIMELINE_EVENT_NOT_FOUND = 4009;
    /** 错位时空关联源不是当前宠物下的手写记录，或当前用户无权编辑该记录（契约 TIMELINE_SPACETIME_SOURCE_INVALID）。 */
    public static final int TIMELINE_SPACETIME_SOURCE_INVALID = 4010;
    /** 错位时空组不存在、不属于路径宠物，或当前查看者可见记录不足 2 条（契约 TIMELINE_SPACETIME_GROUP_NOT_FOUND）。 */
    public static final int TIMELINE_SPACETIME_GROUP_NOT_FOUND = 4011;
    /** 目标用户不存在。1203 已被契约保留给「手机号不在白名单」，这里改用 1204。 */
    public static final int USER_NOT_FOUND = 1204;
    public static final int INVALID_AVATAR_CONFIG = 5001;
    public static final int AVATAR_RENDER_UNAVAILABLE = 5002;
    public static final int INTERNAL_ERROR = 5000;

    private PetsErrorCode()
    {
    }
}
