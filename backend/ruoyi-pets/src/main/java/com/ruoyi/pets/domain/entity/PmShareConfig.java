package com.ruoyi.pets.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 小程序固定页面分享配置，对应 pm_share_config。
 *
 * <p>动态内容页仍由页面根据当前帖子、投票或宠物字段生成分享信息；
 * 本表只维护首页、我的页等没有业务内容变量的固定页面。</p>
 */
@Data
@TableName("pm_share_config")
public class PmShareConfig implements Serializable
{
    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;
    /** 页面唯一配置键，例如 community_home、mine_home */
    private String configKey;
    private String pageName;
    private Boolean enabled;
    private String title;
    private String imageUrl;
    /** 小程序站内页面路径，可携带固定 query */
    private String linkPath;
    private String remark;
    private Long createdBy;
    private Long updatedBy;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
