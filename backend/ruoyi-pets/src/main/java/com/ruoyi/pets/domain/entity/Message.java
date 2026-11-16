package com.ruoyi.pets.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("messages")
public class Message implements Serializable
{
    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private String messageType;
    private String title;
    private String body;
    private String payload;
    private String dedupeKey;
    private Boolean isRead;
    private LocalDateTime readAt;
    private LocalDateTime createdAt;
}
