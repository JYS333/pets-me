package com.ruoyi.pets.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;

import lombok.Data;

/**
 * 宠物周/月榜单批次。
 */
@Data
@TableName("pet_ranking_periods")
public class PetRankingPeriod implements Serializable
{
    private static final long serialVersionUID = 1L;
    @TableId(type = IdType.AUTO)
    private Long id;
    /** week/month */
    private String periodType;
    private LocalDate periodStart;
    private LocalDate periodEnd;
    private String categoryL1Id;
    private String categoryL1NameSnapshot;
    /** open/published/cancelled */
    private String status;
    private LocalDateTime publishedAt;
    private Long createdBy;
    private Long updatedBy;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
