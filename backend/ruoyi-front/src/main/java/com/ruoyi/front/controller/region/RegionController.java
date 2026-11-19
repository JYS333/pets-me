package com.ruoyi.front.controller.region;

import com.ruoyi.front.web.ClientIpResolver;
import com.ruoyi.front.web.MiniApiResponse;
import com.ruoyi.pets.domain.result.RegionResponses.IpLocationView;
import com.ruoyi.pets.domain.result.RegionResponses.ProvinceLevel;
import com.ruoyi.pets.service.region.IpRegionService;
import com.ruoyi.pets.service.region.RegionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 省市区字典与 IP 归属地。
 *
 * <p>两者都是匿名可读的字典能力：省市区用于注册/发帖的城市选择，
 * IP 归属地用于端上展示「IP 属地：xx省」并供后端在发布内容时落快照。
 * 返回结构只含编码与名称，不含经纬度、热搜、行政级别等扩展字段。</p>
 */
@Tag(name = "省市区与归属地", description = "省市区结构树、IP 归属地解析")
@RestController
@RequestMapping("/api/v1/regions")
public class RegionController
{
    private final RegionService regionService;
    private final IpRegionService ipRegionService;

    public RegionController(RegionService regionService, IpRegionService ipRegionService)
    {
        this.regionService = regionService;
        this.ipRegionService = ipRegionService;
    }

    @Operation(
            summary = "省市区结构树（匿名可读）",
            description = "三级结构：`provinceId/provinceCode/provinceDesc` + `citys[]`"
                    + "（`cityId/cityCode/cityDesc` + `countys[]`，`countyId/countyCode/countyDesc`）。"
                    + "只返回启用项；`id` 为区域主键（稳定），`code` 为行政区划代码。"
                    + "直辖市只有一个地级节点（如「上海市」），直筒子市的第三级为街道。")
    @SecurityRequirements
    @GetMapping("/tree")
    public MiniApiResponse<List<ProvinceLevel>> tree()
    {
        return MiniApiResponse.success(regionService.listTree(true));
    }

    @Operation(
            summary = "IP 归属地（匿名可读）",
            description = "不传 `ip` 时按当前请求的真实客户端 IP（X-Forwarded-For 最左段）解析；"
                    + "命中省级行政区返回 `located=true` 与省份 `provinceId/provinceCode/provinceDesc`；"
                    + "境外、内网、未收录 IP 返回 `located=false` 且省份字段为 null。"
                    + "返回体不回显原始 IP，只有城市与运营商。")
    @SecurityRequirements
    @GetMapping("/locate")
    public MiniApiResponse<IpLocationView> locate(@RequestParam(required = false) String ip)
    {
        String target = (ip == null || ip.isBlank()) ? ClientIpResolver.currentIp() : ip;
        return MiniApiResponse.success(ipRegionService.locate(target));
    }
}
