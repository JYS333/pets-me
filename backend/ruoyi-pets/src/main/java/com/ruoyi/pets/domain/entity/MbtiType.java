package com.ruoyi.pets.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 宠物性格测试 16 型文案，对应 mbti_types。
 */
@Data
@TableName("mbti_types")
public class MbtiType implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 四位类型位，维度顺序 E/A/B/N，1=活跃/粘人/胆大/敏感 */
    @TableId(type = IdType.INPUT)
    private String bitKey;
    private String typeCode;
    private String typeName;
    private String portrait;
    /** 性格标签 JSON 数组字符串 */
    private String tags;
    private String advice;
    private String version;
    private Boolean enabled;
    private Integer sortOrder;
    private Long createdBy;
    private Long updatedBy;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
