package com.ruoyi.pets.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;

import lombok.Data;

/**
 * 宠物档案（schema v3.0）：主管理员、分类快照、照片墙、共同养护与 MBTI 投影。
 */
@Data
@TableName("pets")
public class Pet implements Serializable
{
    private static final long serialVersionUID = 1L;
    @TableId(type = IdType.AUTO)
    private Long id;
    /** 唯一主管理员用户 ID */
    private Long adminUserId;
    private String name;
    private String categoryL1Id;
    private String categoryId;
    private String categoryNameSnapshot;
    private String gender;
    private LocalDate birthday;
    private LocalDate homeDate;
    private Boolean neutered;
    /** 是否公开绝育状态；默认否 */
    private Boolean neuteredVisible;
    /** 性格标签 JSON 数组 */
    private String personality;
    private String intro;
    private Long avatarFileId;
    private String avatarUrl;
    private Integer likeCount;
    private String visibility;
    private Boolean timelinePublic;
    /** 是否公开照片墙；默认是 */
    private Boolean wallPublic;
    private Integer memberLimit;
    private String status;
    private Integer sortOrder;
    private String mbtiTypeCode;
    private String mbtiBitKey;
    private LocalDateTime mbtiTestedAt;
    private Long createdBy;
    private Long updatedBy;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
