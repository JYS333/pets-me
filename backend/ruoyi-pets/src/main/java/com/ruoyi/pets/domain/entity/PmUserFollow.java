package com.ruoyi.pets.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDateTime;

import lombok.Data;

/**
 * 用户关注关系，联合主键保证幂等。
 */
@Data
@TableName("pm_user_follow")
public class PmUserFollow implements Serializable
{
    private static final long serialVersionUID = 1L;
    @TableId(type = IdType.INPUT)
    private Long followerId;
    private Long followeeId;
    private Long createdBy;
    private Long updatedBy;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
