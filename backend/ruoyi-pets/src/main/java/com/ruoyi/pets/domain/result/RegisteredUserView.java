package com.ruoyi.pets.domain.result;

/**
 * 管理端「注册用户」视图：只包含查看所需字段，手机号为脱敏值。
 *
 * @param userId 用户 ID
 * @param publicUserNo 公开用户号
 * @param nickname 昵称
 * @param avatarUrl 头像
 * @param bio 简介
 * @param gender 性别：0 不公开、1 男、2 女
 * @param isGenderVisible 性别是否公开
 * @param birthday 生日，空串表示未填
 * @param city 城市，空串表示未填
 * @param phoneMasked 脱敏手机号，未绑定为空串
 * @param phoneBound 是否已绑定手机号
 * @param registrationStatus `registered` / `unregistered`
 * @param accountStatus `active` / `disabled`
 * @param registeredAt 注册时间，未注册为空串
 * @param userCreatedAt 账号创建时间
 * @param lastLoginAt 最近登录时间，可为空串
 * @param postCount 帖子数
 * @param likeCount 获赞数
 * @param createdVoteCount 发起投票数
 * @param petCount 宠物数
 * @param followerCount 粉丝数
 * @param followingCount 关注数
 * @param appId 小程序 AppID
 * @param openid 小程序 openid（仅管理端定位联调账号使用，不导出）
 * @param unionid 微信开放平台 unionid，可为空串
 */
public record RegisteredUserView(
        String userId,
        String publicUserNo,
        String nickname,
        String avatarUrl,
        String bio,
        int gender,
        boolean isGenderVisible,
        String birthday,
        String city,
        String phoneMasked,
        boolean phoneBound,
        String registrationStatus,
        String accountStatus,
        String registeredAt,
        String userCreatedAt,
        String lastLoginAt,
        long postCount,
        long likeCount,
        long createdVoteCount,
        long petCount,
        long followerCount,
        long followingCount,
        String appId,
        String openid,
        String unionid)
{
}
