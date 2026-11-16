package com.ruoyi.pets.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("media_files")
public class MediaFile implements Serializable
{
    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long ownerUserId;
    private String storageType;
    private String objectKey;
    private String url;
    private String mime;
    private Long size;
    private Integer width;
    private Integer height;
    private String sha256;
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime expiresAt;
}
