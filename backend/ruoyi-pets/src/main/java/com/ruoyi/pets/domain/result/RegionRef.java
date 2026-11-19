package com.ruoyi.pets.domain.result;

import java.io.Serializable;

/**
 * 内容发布地省份：写入帖子等内容的快照值。
 *
 * <p>{@code id} 对应 pm_region.id，{@code code} 为行政区划代码，{@code name} 为落库的名称快照。
 * 解析不到国内省份时整体为 {@code null}，内容表省份列保存 NULL（不写「未知」「海外」等占位值）。</p>
 */
public record RegionRef(Long id, String code, String name) implements Serializable
{
    public static RegionRef of(Long id, String code, String name)
    {
        return new RegionRef(id, code, name);
    }
}
