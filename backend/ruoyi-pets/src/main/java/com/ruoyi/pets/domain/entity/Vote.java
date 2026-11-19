package com.ruoyi.pets.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDateTime;

import lombok.Data;

/**
 * 投票主体，挂在 posts 记录上。
 */
@Data
@TableName("votes")
public class Vote implements Serializable
{
    private static final long serialVersionUID = 1L;
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long postId;
    private String question;
    /** open/closed/cancelled */
    private String status;
    private LocalDateTime deadlineAt;
    private LocalDateTime closedAt;
    private Integer totalVotes;
    private Long createdBy;
    private Long updatedBy;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
