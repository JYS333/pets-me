package com.ruoyi.pets.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDateTime;

import lombok.Data;

/**
 * 已发布榜单条目，展示不依赖实时表。
 */
@Data
@TableName("pet_ranking_snapshots")
public class PetRankingSnapshot implements Serializable
{
    private static final long serialVersionUID = 1L;
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long periodId;
    private Integer rankNo;
    private Long petId;
    private Long ownerId;
    private String nameSnapshot;
    private String categoryId;
    private String categoryNameSnapshot;
    private String categoryL1Id;
    private String categoryL1NameSnapshot;
    private String photoUrl;
    private Integer likeCount;
    private Long createdBy;
    private Long updatedBy;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
