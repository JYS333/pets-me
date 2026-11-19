package com.ruoyi.pets.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDateTime;

import lombok.Data;

/**
 * 社区帖子（晒图）与投票载体。
 */
@Data
@TableName("posts")
public class Post implements Serializable
{
    private static final long serialVersionUID = 1L;
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    /** image/vote */
    private String cardType;
    private String content;
    private String coverUrl;
    private Integer imageWidth;
    private Integer imageHeight;
    private String categoryL1Id;
    /** 话题标签 JSON 数组 */
    private String tags;
    private Long petId;
    /** 发布地省份ID（pm_region.id，按请求 IP 解析，解析不到为 null） */
    private Long provinceId;
    /** 发布地省份名称快照 */
    private String provinceName;
    /** draft/pending/published/rejected */
    private String reviewStatus;
    private Integer likeCount;
    private LocalDateTime publishedAt;
    private Long createdBy;
    private Long updatedBy;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
