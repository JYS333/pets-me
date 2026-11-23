package com.ruoyi.pets.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 页面图片配置：同一个 `asset_key` 下可以配置一张或多张图片。
 *
 * <p>小程序按 key 取图（首页 Banner、运营图片位等），图片地址与宽高来自
 * {@code media_files} 的上传解析结果，不接受客户端传入。</p>
 *
 * <p>Banner 等运营位需要点击行为，因此每张图片还带一组跳转配置：
 * {@code jumpType} 取 {@code none|page|tab|webview|copy}，{@code jumpPath} 是与之匹配的目标
 * （站内页面路径 / http(s) 地址 / 复制文案）。分享卡片标题与图片不走本表，见
 * {@code pm_share_config}。</p>
 */
@Data
@TableName("pm_page_assets")
public class PageAsset implements Serializable
{
    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;
    /** 页面资源键：小写字母/数字/短横线 */
    private String assetKey;
    private Long mediaFileId;
    private String url;
    private Integer width;
    private Integer height;
    private String title;
    private Integer sortOrder;
    private Boolean enabled;
    /** 点击跳转方式：none|page|tab|webview|copy */
    private String jumpType;
    /** 点击跳转目标：page/tab 为站内页面路径，webview 为 http(s) 地址，copy 为复制文本 */
    private String jumpPath;
    private String remark;
    private Long createdBy;
    private Long updatedBy;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
