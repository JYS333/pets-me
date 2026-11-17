package com.ruoyi.pets.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 宠物性格测试结果，对应 pet_mbti_results。
 */
@Data
@TableName("pet_mbti_results")
public class PetMbtiResult implements Serializable
{
    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long petId;
    private Long userId;
    private String categoryId;
    private String bitKey;
    private String typeCode;
    private String typeName;
    private String testVersion;
    /** 完整结果快照 JSON 字符串 */
    private String resultJson;
    private Long createdBy;
    private Long updatedBy;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
