package com.ruoyi.pets.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDateTime;

import lombok.Data;

/**
 * 帖子点赞关系，联合主键保证幂等。
 */
@Data
@TableName("post_likes")
public class PostLike implements Serializable
{
    private static final long serialVersionUID = 1L;
    @TableId(type = IdType.INPUT)
    private Long postId;
    private Long userId;
    private Long createdBy;
    private Long updatedBy;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
