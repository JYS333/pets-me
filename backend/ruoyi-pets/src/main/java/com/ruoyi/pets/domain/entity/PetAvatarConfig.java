package com.ruoyi.pets.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDateTime;
import lombok.Data;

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
    private String renderStatus;
    private String renderTaskId;
    private String renderVersion;
    private String manifestVersion;
    private String lastErrorCode;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
