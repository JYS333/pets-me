package com.ruoyi.pets.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 省市区行政区划，对应 pm_region。
 *
 * <p>三级结构由 parent_id + level 表达：level=1 省级（parent_id=0）、level=2 地级、level=3 县级。
 * 数据来源与编码规则见 sql/pets-me-region.sql 文件头。</p>
 */
@Data
@TableName("pm_region")
public class PmRegion implements Serializable
{
    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long parentId;
    /** 1省 2市 3区县 */
    private Integer level;
    /** 行政区划代码：省级 6 位、地级 6 位、县级 6 位；港澳台为扩展码 */
    private String code;
    private String name;
    private Integer sortOrder;
    private Boolean enabled;
    private Long createdBy;
    private Long updatedBy;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
