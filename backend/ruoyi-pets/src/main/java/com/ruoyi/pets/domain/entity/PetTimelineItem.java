package com.ruoyi.pets.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("pet_timeline_items")
public class PetTimelineItem implements Serializable
{
    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long petId;
    private LocalDateTime happenedAt;
    private String content;
    private String imageUrl;
    private Long refPostId;
    private String sourceType;
    private Long sourceId;
    private LocalDateTime createdAt;
}
