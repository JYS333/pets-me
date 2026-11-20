package com.ruoyi.pets.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;

import lombok.Data;

/**
 * 疫苗、驱虫、洗护等健康记录。
 */
@Data
@TableName("pet_care_records")
public class PetCareRecord implements Serializable
{
    private static final long serialVersionUID = 1L;
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long petId;
    /** 见 {@link com.ruoyi.pets.domain.PetCareTypes} */
    private String type;
    private String title;
    private String productName;
    private LocalDate happenedAt;
    private LocalDate nextDueAt;
    private Long createdBy;
    private Long updatedBy;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
