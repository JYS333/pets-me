package com.ruoyi.pets.domain.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("post_likes")
public class PostLike implements Serializable
{
    private static final long serialVersionUID = 1L;

    private Long postId;
    private Long userId;
    private LocalDateTime createdAt;
}
