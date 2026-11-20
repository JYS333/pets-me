package com.ruoyi.pets.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDateTime;

import lombok.Data;

/**
 * 互动、服务、系统三类站内消息。
 */
@Data
@TableName("messages")
public class Message implements Serializable
{
    private static final long serialVersionUID = 1L;
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    /** interaction/service/system */
    private String messageType;
    private String title;
    private String body;
    /** 类型化 JSON */
    private String payload;
    /** post/vote/post_review/vote_review/pet/user/none */
    private String targetType;
    private Long targetId;
    private String dedupeKey;
    private Boolean isRead;
    private LocalDateTime readAt;
    private Long createdBy;
    private Long updatedBy;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
