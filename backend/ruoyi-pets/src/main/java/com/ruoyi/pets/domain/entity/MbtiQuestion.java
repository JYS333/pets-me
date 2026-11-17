package com.ruoyi.pets.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 宠物性格测试题库，对应 mbti_questions。
 */
@Data
@TableName("mbti_questions")
public class MbtiQuestion implements Serializable
{
    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.INPUT)
    private String id;
    private String species;
    private String dimension;
    private String question;
    /** 选项 JSON 数组字符串，固定两项：[{key,pole,text}] */
    private String options;
    private Boolean isTiebreaker;
    private Boolean enabled;
    private String version;
    private Integer sortOrder;
    private Long createdBy;
    private Long updatedBy;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
