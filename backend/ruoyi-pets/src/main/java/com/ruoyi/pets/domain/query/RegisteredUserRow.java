package com.ruoyi.pets.domain.query;

import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 管理端「注册用户」列表行：认证域账号 + 社区资料 + 手机号密文的聚合结果。
 *
 * <p>手机号在查询层只取密文（`phone_ciphertext`），由服务层解密后转成脱敏值，
 * 不得把密文或明文带出到接口响应。</p>
 */
@Data
public class RegisteredUserRow
{
    private Long userId;
    /** pm_user.status：0 正常、1 禁用 */
    private Integer userStatus;
    private String appId;
    /** 小程序 openid：管理端只读展示，用于定位联调账号；不参与导出 */
    private String openid;
    /** 微信开放平台 unionid，可能为空 */
    private String unionid;
    private LocalDateTime userCreatedAt;
    private LocalDateTime lastLoginAt;

    private String publicUserNo;
    private String nickname;
    private String avatarUrl;
    private String bio;
    /** 0 不公开、1 男、2 女 */
    private Integer gender;
    private Boolean isGenderVisible;
    private LocalDate birthday;
    private String city;
    private LocalDateTime registeredAt;

    private Integer postCount;
    private Integer likeCount;
    private Integer createdVoteCount;
    private Integer petCount;
    private Integer followerCount;
    private Integer followingCount;

    /** 认证域手机号密文，仅服务层内部使用 */
    private String phoneCiphertext;
    private String phoneCountryCode;
}
