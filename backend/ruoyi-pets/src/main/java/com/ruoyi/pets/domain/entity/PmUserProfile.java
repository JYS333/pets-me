package com.ruoyi.pets.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("pm_user_profile")
public class PmUserProfile implements Serializable
{
    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.INPUT)
    private Long userId;
    private String nickname;
    private String avatarUrl;
    private String bio;
    private Integer postCount;
    private Integer likeCount;
    private Integer createdVoteCount;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
