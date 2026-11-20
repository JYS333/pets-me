package com.ruoyi.pets.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDateTime;

import lombok.Data;

/**
 * 机审、人审、举报和抽查任务。
 */
@Data
@TableName("audit_tasks")
public class AuditTask implements Serializable
{
    private static final long serialVersionUID = 1L;
    @TableId(type = IdType.AUTO)
    private Long id;
    /** post/vote/image/profile */
    private String targetType;
    private Long targetId;
    /** machine/human/report/spot-check */
    private String source;
    /** pending/passed/rejected/error */
    private String machineStatus;
    /** pending/approved/rejected */
    private String humanStatus;
    private String rejectReason;
    private String providerTraceId;
    /** 图片子任务所属的内容审核主任务 ID */
    private Long parentAuditId;
    private Long operatorId;
    private Long reportId;
    private Long createdBy;
    private Long updatedBy;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private LocalDateTime finishedAt;
}
