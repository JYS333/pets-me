package com.ruoyi.pets.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDateTime;

import lombok.Data;

/**
 * 宠物形象配置与渲染状态。
 */
@Data
@TableName("pet_avatar_configs")
public class PetAvatarConfig implements Serializable
{
    private static final long serialVersionUID = 1L;
    @TableId(type = IdType.INPUT)
    private Long petId;
    private String baseId;
    private String coatColor;
    private String patternId;
    private String patternColor;
    private String eyeColor;
    private String pawColor;
    private String tail;
    private String configJson;
    private String staticImageUrl;
    private String frameUrls;
    /** draft/processing/ready/failed */
    private String renderStatus;
    private String renderTaskId;
    private String renderVersion;
    private String manifestVersion;
    private String lastErrorCode;
    private Long createdBy;
    private Long updatedBy;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
