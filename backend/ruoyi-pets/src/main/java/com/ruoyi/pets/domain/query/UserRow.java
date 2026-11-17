package com.ruoyi.pets.domain.query;

import lombok.Data;

/**
 * 用户搜索与关注列表的轻量行。
 */
@Data
public class UserRow
{
    private Long userId;
    private String publicUserNo;
    private String nickname;
    private String avatarUrl;
    private String bio;
    private java.time.LocalDateTime followedAt;
}
