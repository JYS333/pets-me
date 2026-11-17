package com.ruoyi.pets.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;

import lombok.Data;

/**
 * 宠物周获赞统计。
 */
@Data
@TableName("pet_weekly_stats")
public class PetWeeklyStats implements Serializable
{
    private static final long serialVersionUID = 1L;
    @TableId(type = IdType.INPUT)
    private Long petId;
    private LocalDate weekStart;
    private Integer likeCount;
    private Long createdBy;
    private Long updatedBy;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
