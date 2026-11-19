package com.ruoyi.pets.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDateTime;

import lombok.Data;

/**
 * 宠物点赞关系。
 */
@Data
@TableName("pet_likes")
public class PetLike implements Serializable
{
    private static final long serialVersionUID = 1L;
    @TableId(type = IdType.INPUT)
    private Long petId;
    private Long userId;
    private Long createdBy;
    private Long updatedBy;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
