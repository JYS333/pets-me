package com.ruoyi.pets.support;

import com.ruoyi.pets.domain.entity.Post;
import com.ruoyi.pets.domain.result.RegionRef;

/**
 * 内容表发布地省份的写入口径。
 *
 * <p>统一在这里写 province_id / province_name，避免各内容服务各写一套：
 * 有解析结果就写快照，解析不到就写 NULL（不写「未知」「海外」等占位值）。
 * 后续新增评论、回复等内容表时，沿用同样两列并调用本类。</p>
 */
public final class RegionSupport
{
    private RegionSupport()
    {
    }

    public static void apply(Post post, RegionRef region)
    {
        if (post == null)
        {
            return;
        }
        post.setProvinceId(region == null ? null : region.id());
        post.setProvinceName(region == null ? null : region.name());
    }
}
