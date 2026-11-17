package com.ruoyi.pets.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDateTime;

import lombok.Data;

/**
 * 投票选项，最多 4 个，可带 1 张配图。
 */
@Data
@TableName("vote_options")
public class VoteOption implements Serializable
{
    private static final long serialVersionUID = 1L;
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long voteId;
    private String text;
    private Long imageFileId;
    private String imageUrl;
    private Integer imageWidth;
    private Integer imageHeight;
    private Integer voteCount;
    private Integer sortOrder;
    private Long createdBy;
    private Long updatedBy;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
