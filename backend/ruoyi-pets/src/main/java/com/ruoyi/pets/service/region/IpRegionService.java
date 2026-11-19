package com.ruoyi.pets.service.region;

import com.ruoyi.pets.config.PetsProperties;
import com.ruoyi.pets.domain.result.RegionRef;
import com.ruoyi.pets.domain.result.RegionResponses.IpLocationView;
import jakarta.annotation.PostConstruct;
import java.io.InputStream;
import java.util.LinkedHashMap;
import java.util.Map;
import org.lionsoul.ip2region.xdb.LongByteArray;
import org.lionsoul.ip2region.xdb.Searcher;
import org.lionsoul.ip2region.xdb.Version;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.stereotype.Service;

/**
 * IP → 省份解析。
 *
 * <p>数据源是本地维护的 ip2region v4 xdb（resources/ip/ip2region_v4.xdb，约 11 MB），
 * 启动时整库读入堆内，查询为纯内存二分，无外部服务、无网络调用。
 * 更新数据只需替换 xdb 并重启（见 tools/ip/README.md）。</p>
 *
 * <p>region 字段格式为 {@code 国家|省|市|ISP|国家代码}，例如
 * {@code 中国|江苏省|南京市|电信|CN}。境外 IP、内网 IP、未收录 IP 一律返回 located=false，
 * 调用方据此把内容表的省份列留空，不要写「未知」等占位值。</p>
 */
@Service
public class IpRegionService
{
    private static final Logger LOG = LoggerFactory.getLogger(IpRegionService.class);

    private static final String EMPTY = "0";

    private final PetsProperties properties;
    private final RegionService regionService;
    private final ResourceLoader resourceLoader;

    private volatile Searcher searcher;
    private volatile boolean unavailable;

    /** ip → 解析结果，避免同一来源 IP 反复二分；超过上限淘汰最旧条目 */
    private final Map<String, IpLocationView> cache = new LinkedHashMap<>(256, 0.75f, true)
    {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, IpLocationView> eldest)
        {
            return size() > 8192;
        }
    };

    public IpRegionService(PetsProperties properties, RegionService regionService, ResourceLoader resourceLoader)
    {
        this.properties = properties;
        this.regionService = regionService;
        this.resourceLoader = resourceLoader;
    }

    @PostConstruct
    void init()
    {
        PetsProperties.Region config = properties.getRegion();
        if (!config.isEnabled())
        {
            LOG.info("IP 归属地解析已关闭（pets.region.enabled=false），内容不记录省份");
            return;
        }
        load(config.getXdbLocation());
    }

    /**
     * 解析 IP 归属地。永不抛异常：库缺失、IP 非法、查询失败都返回 located=false。
     */
    public IpLocationView locate(String ip)
    {
        if (ip == null || ip.isBlank())
        {
            return notLocated();
        }
        String normalized = ip.trim();
        // 只支持 IPv4 库；IPv6 或畸形值直接跳过，避免污染缓存
        if (!normalized.matches("\\d{1,3}(\\.\\d{1,3}){3}"))
        {
            return notLocated();
        }
        synchronized (cache)
        {
            IpLocationView cached = cache.get(normalized);
            if (cached != null)
            {
                return cached;
            }
        }
        IpLocationView view = search(normalized);
        synchronized (cache)
        {
            cache.put(normalized, view);
        }
        return view;
    }

    /**
     * 解析 IP 所属省份，供内容落库使用；解析不到返回 null。
     */
    public RegionRef provinceOf(String ip)
    {
        IpLocationView view = locate(ip);
        if (!view.located())
        {
            return null;
        }
        return RegionRef.of(view.provinceId(), view.provinceCode(), view.provinceDesc());
    }

    private IpLocationView search(String ip)
    {
        Searcher current = searcher;
        if (current == null || unavailable)
        {
            return notLocated();
        }
        try
        {
            String region = current.search(ip);
            return toView(region);
        }
        catch (Exception e)
        {
            // 查询失败只影响这一条内容，不阻断发布
            LOG.debug("IP 归属地查询失败：{}", e.getMessage());
            return notLocated();
        }
    }

    private IpLocationView toView(String region)
    {
        if (region == null || region.isBlank())
        {
            return notLocated();
        }
        String[] fields = region.split("\\|", -1);
        String country = field(fields, 0);
        String provinceName = field(fields, 1);
        String city = field(fields, 2);
        String isp = field(fields, 3);

        RegionRef province = regionService.matchProvince(provinceName);
        if (province == null)
        {
            // 港澳台等场景省份字段可能残缺，再用城市名兜底匹配一次
            province = regionService.matchProvince(city);
        }
        if (province == null)
        {
            if (!EMPTY.equals(country))
            {
                LOG.debug("IP 归属地未匹配到国内省份：country={}", country);
            }
            return notLocated();
        }
        return new IpLocationView(true, province.id(), province.code(), province.name(),
                EMPTY.equals(city) ? null : city,
                EMPTY.equals(isp) ? null : isp);
    }

    private void load(String location)
    {
        try
        {
            Resource resource = resourceLoader.getResource(location);
            if (!resource.exists())
            {
                unavailable = true;
                LOG.warn("IP 库不存在（{}），省份解析降级为不记录；请检查 resources/ip/ip2region_v4.xdb", location);
                return;
            }
            try (InputStream in = resource.getInputStream())
            {
                LongByteArray buffer = Searcher.loadContentFromInputStream(in);
                this.searcher = Searcher.newWithBuffer(Version.IPv4, buffer);
                LOG.info("IP 归属地库加载完成：{}（{} 字节）", location, buffer.length());
            }
        }
        catch (Exception e)
        {
            unavailable = true;
            LOG.warn("IP 归属地库加载失败（{}），省份解析降级为不记录：{}", location, e.getMessage());
        }
    }

    private static String field(String[] fields, int index)
    {
        if (index >= fields.length)
        {
            return EMPTY;
        }
        String value = fields[index] == null ? "" : fields[index].trim();
        return value.isEmpty() ? EMPTY : value;
    }

    private static IpLocationView notLocated()
    {
        return new IpLocationView(false, null, null, null, null, null);
    }
}
