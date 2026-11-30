package com.ruoyi.pets.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDateTime;

import lombok.Data;

/**
 * 宠物成长时间线节点，支持标题、正文和最多 3 张照片。
 */
@Data
@TableName("pet_timeline_events")
public class PetTimelineEvent implements Serializable
{
    private static final long serialVersionUID = 1L;
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long petId;
    private String title;
    private String body;
    private LocalDateTime occurredAt;
    /** public/private */
    private String visibility;
    /** manual/care */
    private String origin;
    private String careType;
    private Long sourceCareRecordId;
    /** 错位时空组 ID：同一宠物下的手写记录共享同一值，未分组为 null；origin=care 不得有值。 */
    private String spacetimeGroupId;
    /** 原作者，后续编辑不得覆盖 */
    private Long createdBy;
    private Long updatedBy;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
