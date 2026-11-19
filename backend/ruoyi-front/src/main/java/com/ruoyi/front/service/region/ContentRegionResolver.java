package com.ruoyi.front.service.region;

import com.ruoyi.front.web.ClientIpResolver;
import com.ruoyi.pets.domain.result.RegionRef;
import com.ruoyi.pets.service.region.IpRegionService;
import org.springframework.stereotype.Component;

/**
 * 内容发布地省份的取数入口。
 *
 * <p>当前请求 IP 由 {@link ClientIpResolver} 取（nginx 反代后取 X-Forwarded-For 最左段），
 * 省份由 {@link IpRegionService} 查本地 ip2region v4 库得到，命中 pm_region 后返回稳定 id/code/name。</p>
 *
 * <p>帖子、投票已接入；评论、回复在一期明确不做（PRD §2.2），后续新增内容表时沿用同一入口，
 * 保证「内容表 province_id / province_name 两列 + 本类取数」这套口径不变。</p>
 */
@Component
public class ContentRegionResolver
{
    private final IpRegionService ipRegionService;

    public ContentRegionResolver(IpRegionService ipRegionService)
    {
        this.ipRegionService = ipRegionService;
    }

    /** 当前请求的省份；解析不到返回 null（落库时省份列留空）。 */
    public RegionRef currentProvince()
    {
        return provinceOf(ClientIpResolver.currentIp());
    }

    /** 指定 IP 的省份（前端显式传 IP 时使用）。 */
    public RegionRef provinceOf(String ip)
    {
        return ipRegionService.provinceOf(ip);
    }
}
