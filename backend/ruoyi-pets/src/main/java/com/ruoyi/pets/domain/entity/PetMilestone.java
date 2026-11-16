package com.ruoyi.pets.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("pet_milestones")
public class PetMilestone implements Serializable
{
    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long petId;
    private String type;
    private LocalDate happenedAt;
    private String title;
    private String description;
    private String imageUrl;
    private String sourceType;
    private Long sourceId;
    private LocalDateTime createdAt;
}
