package com.ruoyi.pets.service.region;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.ruoyi.pets.config.PetsProperties;
import com.ruoyi.pets.domain.entity.PmRegion;
import com.ruoyi.pets.domain.result.RegionRef;
import com.ruoyi.pets.domain.result.RegionResponses.IpLocationView;
import com.ruoyi.pets.mapper.PmRegionMapper;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.DefaultResourceLoader;

/**
 * IP → 省份解析：真实读取 resources/ip/ip2region_v4.xdb，只把区域表换成内存桩。
 *
 * <p>断言的是「解析结果能落到 pm_region 的稳定 id/code/name」，也就是内容表 province_id 的来源。</p>
 */
class IpRegionServiceTest
{
    private IpRegionService ipRegionService;

    @BeforeEach
    void setUp()
    {
        PmRegionMapper mapper = mock(PmRegionMapper.class);
        when(mapper.selectList(any())).thenReturn(List.of(
                region(1L, "110000", "北京市"),
                region(2L, "310000", "上海市"),
                region(3L, "320000", "江苏省"),
                region(4L, "330000", "浙江省"),
                region(5L, "440000", "广东省"),
                region(6L, "810000", "香港特别行政区"),
                region(7L, "710000", "台湾省")));

        PetsProperties properties = new PetsProperties();
        properties.getRegion().setEnabled(true);
        properties.getRegion().setXdbLocation("classpath:ip/ip2region_v4.xdb");

        RegionService regionService = new RegionService(mapper);
        ipRegionService = new IpRegionService(properties, regionService, new DefaultResourceLoader());
        ipRegionService.init();
    }

    @Test
    @DisplayName("国内 IP 解析到省份并带上稳定 id/code")
    void locateChineseIp()
    {
        IpLocationView nanjing = ipRegionService.locate("114.114.114.114");
        assertThat(nanjing.located()).isTrue();
        assertThat(nanjing.provinceDesc()).isEqualTo("江苏省");
        assertThat(nanjing.provinceCode()).isEqualTo("320000");
        assertThat(ipRegionService.provinceOf("114.114.114.114"))
                .isEqualTo(new RegionRef(3L, "320000", "江苏省"));

        IpLocationView hangzhou = ipRegionService.locate("223.5.5.5");
        assertThat(hangzhou.provinceDesc()).isEqualTo("浙江省");
        assertThat(hangzhou.city()).isEqualTo("杭州市");
    }

    @Test
    @DisplayName("直辖市与港澳台按省级行政区返回")
    void locateMunicipalityAndSpecialRegion()
    {
        assertThat(ipRegionService.locate("101.226.4.6").provinceDesc()).isEqualTo("上海市");
        assertThat(ipRegionService.locate("1.2.4.8").provinceDesc()).isEqualTo("北京市");
        assertThat(ipRegionService.locate("203.198.23.5").provinceDesc()).isEqualTo("香港特别行政区");
    }

    @Test
    @DisplayName("境外、内网与非法 IP 一律 located=false，不写占位值")
    void locateNonChineseIpReturnsNotLocated()
    {
        IpLocationView google = ipRegionService.locate("8.8.8.8");
        assertThat(google.located()).isFalse();
        assertThat(google.provinceDesc()).isNull();
        assertThat(ipRegionService.provinceOf("8.8.8.8")).isNull();

        assertThat(ipRegionService.locate("192.168.1.10").located()).isFalse();
        assertThat(ipRegionService.locate("10.0.0.1").located()).isFalse();
        assertThat(ipRegionService.locate("").located()).isFalse();
        assertThat(ipRegionService.locate(null).located()).isFalse();
        assertThat(ipRegionService.locate("2400:3200::1").located()).isFalse();
        assertThat(ipRegionService.locate("not-an-ip").located()).isFalse();
    }

    @Test
    @DisplayName("关闭开关后不做任何解析")
    void disabledReturnsNotLocated()
    {
        PmRegionMapper mapper = mock(PmRegionMapper.class);
        when(mapper.selectList(any())).thenReturn(List.of(region(3L, "320000", "江苏省")));
        PetsProperties properties = new PetsProperties();
        properties.getRegion().setEnabled(false);

        IpRegionService disabled = new IpRegionService(
                properties, new RegionService(mapper), new DefaultResourceLoader());
        disabled.init();

        assertThat(disabled.locate("114.114.114.114").located()).isFalse();
    }

    private static PmRegion region(long id, String code, String name)
    {
        PmRegion region = new PmRegion();
        region.setId(id);
        region.setParentId(0L);
        region.setLevel(1);
        region.setCode(code);
        region.setName(name);
        region.setEnabled(true);
        region.setSortOrder((int) id);
        return region;
    }
}
