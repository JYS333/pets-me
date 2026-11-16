package com.ruoyi.pets.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("audit_tasks")
public class AuditTask implements Serializable
{
    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;
    private String targetType;
    private Long targetId;
    private String machineStatus;
    private String humanStatus;
    private String rejectReason;
    private String providerTraceId;
    private Long operatorId;
    private LocalDateTime createdAt;
    private LocalDateTime finishedAt;
}
