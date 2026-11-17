package com.ruoyi.pets.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDateTime;

import lombok.Data;

/**
 * 一宠一墙的照片墙布局配置。
 */
@Data
@TableName("pet_photo_walls")
public class PetPhotoWall implements Serializable
{
    private static final long serialVersionUID = 1L;
    @TableId(type = IdType.INPUT)
    private Long petId;
    private String layoutId;
    /** multi 多图模板、single 单图切割 */
    private String mode;
    /** 照片 ID JSON 数组 */
    private String photoIds;
    private Long singlePhotoId;
    private Integer gap;
    private Long createdBy;
    private Long updatedBy;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
