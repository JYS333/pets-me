package com.ruoyi.pets.domain.result;

import java.util.List;

/**
 * 省市区接口出参，字段名与前端约定一致：省 provinceId/provinceCode/provinceDesc、
 * 市 cityId/cityCode/cityDesc（数组键 citys）、区县 countyId/countyCode/countyDesc（数组键 countys）。
 *
 * <p>id 为 pm_region.id（种子固定），code 为行政区划代码；只返回启用项。</p>
 */
public final class RegionResponses
{
    private RegionResponses()
    {
    }

    /** 省级节点 */
    public record ProvinceLevel(
            Long provinceId,
            String provinceCode,
            String provinceDesc,
            List<CityLevel> citys)
    {
    }

    /** 地级节点 */
    public record CityLevel(
            Long cityId,
            String cityCode,
            String cityDesc,
            List<CountyLevel> countys)
    {
    }

    /** 县级节点 */
    public record CountyLevel(
            Long countyId,
            String countyCode,
            String countyDesc)
    {
    }

    /**
     * IP 归属地解析结果。
     *
     * <p>{@code located=false} 表示没匹配到国内省级行政区（内网 IP、未收录 IP、境外 IP、库未加载）；
     * 前端只展示 {@code provinceDesc}，不要把原始 IP 回显给用户。</p>
     */
    public record IpLocationView(
            boolean located,
            Long provinceId,
            String provinceCode,
            String provinceDesc,
            String city,
            String isp)
    {
    }
}
