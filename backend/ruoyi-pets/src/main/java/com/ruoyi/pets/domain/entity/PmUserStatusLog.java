package com.ruoyi.pets.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 小程序用户封禁/解封审计日志。
 */
@Data
@TableName("pm_user_status_logs")
public class PmUserStatusLog implements Serializable
{
    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    /** active/disabled */
    private String beforeStatus;
    /** active/disabled */
    private String afterStatus;
    private String reason;
    private Long operatorId;
    private String operatorName;
    private Long createdBy;
    private Long updatedBy;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
