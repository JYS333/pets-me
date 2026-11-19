package com.ruoyi.web.controller.petadmin;

import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.pets.domain.entity.PmRegion;
import com.ruoyi.pets.service.region.RegionService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 省市区维护：小程序省市区选择器与 IP 归属地落库的字典数据。
 *
 * <p>区域为树形字典，层级由上级决定（省→市→区县，最多三级）；
 * 有下级的区域不允许直接删除，下线请改 enabled=0。</p>
 */
@RestController
@RequestMapping("/pet-admin/region")
public class RegionAdminController extends BaseController
{
    private final RegionService regionService;

    public RegionAdminController(RegionService regionService)
    {
        this.regionService = regionService;
    }

    /** 平铺列表（树表前端自行按 parentId 组装），支持按层级、父级、名称关键字过滤。 */
    @PreAuthorize("@ss.hasPermi('pets:region:list')")
    @GetMapping("/list")
    public AjaxResult list(
            @RequestParam(required = false) Integer level,
            @RequestParam(required = false) Long parentId,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Boolean enabled)
    {
        return AjaxResult.success(regionService.list(level, parentId, keyword, enabled));
    }

    @PreAuthorize("@ss.hasPermi('pets:region:list')")
    @GetMapping("/{id}")
    public AjaxResult getInfo(@PathVariable long id)
    {
        PmRegion region = regionService.getById(id);
        return region == null ? AjaxResult.error("区域不存在") : AjaxResult.success(region);
    }

    @PreAuthorize("@ss.hasPermi('pets:region:add')")
    @Log(title = "省市区区域", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody PmRegion region)
    {
        try
        {
            return AjaxResult.success(regionService.create(
                    region.getParentId(),
                    region.getCode(),
                    region.getName(),
                    region.getSortOrder(),
                    region.getEnabled(),
                    SecurityUtils.getUserId()));
        }
        catch (IllegalArgumentException e)
        {
            return AjaxResult.error(e.getMessage());
        }
    }

    @PreAuthorize("@ss.hasPermi('pets:region:edit')")
    @Log(title = "省市区区域", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody PmRegion region)
    {
        if (region.getId() == null)
        {
            return AjaxResult.error("缺少区域ID");
        }
        try
        {
            return AjaxResult.success(regionService.update(
                    region.getId(),
                    region.getCode(),
                    region.getName(),
                    region.getSortOrder(),
                    region.getEnabled(),
                    SecurityUtils.getUserId()));
        }
        catch (IllegalArgumentException e)
        {
            return AjaxResult.error(e.getMessage());
        }
    }

    @PreAuthorize("@ss.hasPermi('pets:region:remove')")
    @Log(title = "省市区区域", businessType = BusinessType.DELETE)
    @DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable long[] ids)
    {
        try
        {
            for (long id : ids)
            {
                regionService.remove(id);
            }
            return AjaxResult.success();
        }
        catch (IllegalArgumentException e)
        {
            return AjaxResult.error(e.getMessage());
        }
    }
}
