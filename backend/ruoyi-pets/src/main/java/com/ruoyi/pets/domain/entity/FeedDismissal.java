package com.ruoyi.pets.domain.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("feed_dismissals")
public class FeedDismissal implements Serializable
{
    private static final long serialVersionUID = 1L;

    private Long userId;
    private Long postId;
    private LocalDateTime createdAt;
}
