package com.ruoyi.pets.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 小程序协议与规范，对应 pm_policy（契约 §5.41）。
 *
 * <p>`keyword` 是稳定标识，创建后不可修改：设置页入口、登录确认浮层和外部深链都按它寻址。
 * `content` 为富文本 HTML，入库前经 {@code HtmlSanitizer} 过滤脚本、事件属性与危险 URL。</p>
 */
@Data
@TableName("pm_policy")
public class PmPolicy implements Serializable
{
    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;
    /** 稳定协议关键字：小写字母/数字/短横线，创建后不可修改 */
    private String keyword;
    private String title;
    /** 富文本 HTML 正文（已白名单过滤） */
    private String content;
    private Boolean enabled;
    private Integer sortOrder;
    private String remark;
    private Long createdBy;
    private Long updatedBy;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
