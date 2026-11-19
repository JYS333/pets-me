package com.ruoyi.pets.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDateTime;

import lombok.Data;

/**
 * 帖子/投票举报。
 */
@Data
@TableName("reports")
public class Report implements Serializable
{
    private static final long serialVersionUID = 1L;
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long reporterId;
    /** post/vote */
    private String targetType;
    private Long targetId;
    private String reason;
    private String detail;
    /** pending/accepted/rejected */
    private String status;
    private Long handledBy;
    private LocalDateTime handledAt;
    private Long createdBy;
    private Long updatedBy;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
