package com.ruoyi.pets.service.region;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.ruoyi.pets.domain.entity.PmRegion;
import com.ruoyi.pets.domain.result.RegionRef;
import com.ruoyi.pets.domain.result.RegionResponses.ProvinceLevel;
import com.ruoyi.pets.mapper.PmRegionMapper;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * 省市区树组装与省份名称归一化。
 *
 * <p>覆盖两个线上真实会发生的点：ip2region v4 对自治区返回简称（新疆/西藏/广西/宁夏），
 * 直辖市返回带「市」的全称；库里的名称是国标全称。</p>
 */
class RegionServiceTest
{
    private PmRegionMapper mapper;
    private RegionService regionService;

    @BeforeEach
    void setUp()
    {
        mapper = mock(PmRegionMapper.class);
        regionService = new RegionService(mapper);
    }

    @Test
    @DisplayName("三级树只返回启用项，且保持省-市-县层级")
    void listTreeSkipsDisabledRows()
    {
        PmRegion jiangsu = region(1L, 0L, 1, "320000", "江苏省", true, 1);
        PmRegion shanghai = region(2L, 0L, 1, "310000", "上海市", false, 2);
        PmRegion nanjing = region(1001L, 1L, 2, "320100", "南京市", true, 1);
        PmRegion xuanwu = region(10001L, 1001L, 3, "320102", "玄武区", true, 1);
        when(mapper.selectList(any())).thenReturn(List.of(jiangsu, shanghai, nanjing, xuanwu));

        List<ProvinceLevel> tree = regionService.listTree(true);

        assertThat(tree).extracting(ProvinceLevel::provinceDesc).containsExactly("江苏省");
        assertThat(tree.get(0).citys()).extracting(city -> city.cityDesc()).containsExactly("南京市");
        assertThat(tree.get(0).citys().get(0).countys())
                .extracting(county -> county.countyDesc()).containsExactly("玄武区");
        assertThat(tree.get(0).citys().get(0).countys().get(0).countyCode()).isEqualTo("320102");
    }

    @Test
    @DisplayName("管理端读取时不隐藏停用项")
    void listTreeKeepsDisabledRowsForAdmin()
    {
        when(mapper.selectList(any())).thenReturn(List.of(
                region(2L, 0L, 1, "310000", "上海市", false, 1)));

        assertThat(regionService.listTree(false)).hasSize(1);
    }

    @Test
    @DisplayName("ip2region 的自治区简称能匹配到国标全称")
    void matchProvinceHandlesAutonomousRegionShortNames()
    {
        when(mapper.selectList(any())).thenReturn(List.of(
                region(1L, 0L, 1, "650000", "新疆维吾尔自治区", true, 1),
                region(2L, 0L, 1, "540000", "西藏自治区", true, 2),
                region(3L, 0L, 1, "450000", "广西壮族自治区", true, 3),
                region(4L, 0L, 1, "640000", "宁夏回族自治区", true, 4),
                region(5L, 0L, 1, "310000", "上海市", true, 5),
                region(6L, 0L, 1, "810000", "香港特别行政区", true, 6)));

        assertThat(regionService.matchProvince("新疆")).isEqualTo(new RegionRef(1L, "650000", "新疆维吾尔自治区"));
        assertThat(regionService.matchProvince("西藏")).isEqualTo(new RegionRef(2L, "540000", "西藏自治区"));
        assertThat(regionService.matchProvince("广西"))
                .isEqualTo(new RegionRef(3L, "450000", "广西壮族自治区"));
        assertThat(regionService.matchProvince("宁夏"))
                .isEqualTo(new RegionRef(4L, "640000", "宁夏回族自治区"));
        assertThat(regionService.matchProvince("上海市")).isEqualTo(new RegionRef(5L, "310000", "上海市"));
        assertThat(regionService.matchProvince("香港")).isEqualTo(new RegionRef(6L, "810000", "香港特别行政区"));
        assertThat(regionService.matchProvince("0")).isNull();
        assertThat(regionService.matchProvince("California")).isNull();
    }

    @Test
    @DisplayName("区县下不能再建子级，代码必须是数字")
    void createRejectsInvalidLevelAndCode()
    {
        PmRegion county = region(10001L, 1001L, 3, "320102", "玄武区", true, 1);
        when(mapper.selectById(10001L)).thenReturn(county);

        assertThatThrownBy(() -> regionService.create(10001L, "320102001", "某街道", 0, true, 1L))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("最多三级");

        assertThatThrownBy(() -> regionService.create(0L, "AB", "测试省", 0, true, 1L))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("数字");
    }

    @Test
    @DisplayName("有下级的区域拒绝删除，提示改为停用")
    void removeRejectsRegionWithChildren()
    {
        when(mapper.selectById(1L)).thenReturn(region(1L, 0L, 1, "320000", "江苏省", true, 1));
        when(mapper.selectCount(any())).thenReturn(13L);

        assertThatThrownBy(() -> regionService.remove(1L))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("停用");
    }

    private static PmRegion region(long id, long parentId, int level, String code, String name,
            boolean enabled, int sortOrder)
    {
        PmRegion region = new PmRegion();
        region.setId(id);
        region.setParentId(parentId);
        region.setLevel(level);
        region.setCode(code);
        region.setName(name);
        region.setEnabled(enabled);
        region.setSortOrder(sortOrder);
        return region;
    }
}
