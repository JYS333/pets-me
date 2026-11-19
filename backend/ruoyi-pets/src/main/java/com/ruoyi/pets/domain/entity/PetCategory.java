package com.ruoyi.pets.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 宠物一二级分类树，对应 pm_pet_category。
 */
@Data
@TableName("pm_pet_category")
public class PetCategory implements Serializable
{
    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.INPUT)
    private String id;
    private String parentId;
    private Integer level;
    private String code;
    private String name;
    /** 搜索别名 JSON 数组字符串，可为 null */
    private String aliases;
    private Boolean enabled;
    private Integer sortOrder;
    private Long createdBy;
    private Long updatedBy;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
