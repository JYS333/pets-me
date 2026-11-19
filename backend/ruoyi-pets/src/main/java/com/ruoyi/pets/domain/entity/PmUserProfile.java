package com.ruoyi.pets.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;

import lombok.Data;

/**
 * 社区用户资料与统计，对应 pm_user_profile。
 */
@Data
@TableName("pm_user_profile")
public class PmUserProfile implements Serializable
{
    private static final long serialVersionUID = 1L;
    @TableId(type = IdType.INPUT)
    private Long userId;
    /** 公开用户号，用于用户搜索 */
    private String publicUserNo;
    private String nickname;
    private String avatarUrl;
    private String bio;
    /** 0 不公开、1 男、2 女 */
    private Integer gender;
    private Boolean isGenderVisible;
    private LocalDate birthday;
    /** 城市，注册时选填，最多 32 字 */
    private String city;
    /** 完成手机号注册的时间，空表示未注册 */
    private LocalDateTime registeredAt;
    private Integer postCount;
    private Integer likeCount;
    private Integer createdVoteCount;
    private Integer petCount;
    private Integer followerCount;
    private Integer followingCount;
    private Long createdBy;
    private Long updatedBy;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
