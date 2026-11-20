package com.ruoyi.web.controller.petadmin;

import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.pets.domain.command.ShareConfigCommand;
import com.ruoyi.pets.domain.entity.PmShareConfig;
import com.ruoyi.pets.service.share.ShareConfigService;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理端固定页面分享配置。
 */
@RestController
@RequestMapping("/pet-admin/share-configs")
public class ShareConfigAdminController extends BaseController
{
    private final ShareConfigService shareConfigService;

    public ShareConfigAdminController(ShareConfigService shareConfigService)
    {
        this.shareConfigService = shareConfigService;
    }

    @PreAuthorize("@ss.hasPermi('pets:shareConfig:list')")
    @GetMapping("/list")
    public TableDataInfo list()
    {
        startPage();
        List<PmShareConfig> rows = shareConfigService.listAll();
        return getDataTable(rows);
    }

    @PreAuthorize("@ss.hasPermi('pets:shareConfig:list')")
    @GetMapping("/{id}")
    public AjaxResult getInfo(@PathVariable long id)
    {
        PmShareConfig entity = shareConfigService.getById(id);
        return entity == null ? AjaxResult.error("分享配置不存在") : AjaxResult.success(entity);
    }

    @PreAuthorize("@ss.hasPermi('pets:shareConfig:add')")
    @Log(title = "分享配置", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody ShareConfigCommand command)
    {
        try
        {
            return AjaxResult.success(
                    shareConfigService.create(command, SecurityUtils.getUserId()));
        }
        catch (IllegalArgumentException exception)
        {
            return AjaxResult.error(exception.getMessage());
        }
    }

    @PreAuthorize("@ss.hasPermi('pets:shareConfig:edit')")
    @Log(title = "分享配置", businessType = BusinessType.UPDATE)
    @PutMapping("/{id}")
    public AjaxResult edit(@PathVariable long id, @RequestBody ShareConfigCommand command)
    {
        try
        {
            return AjaxResult.success(
                    shareConfigService.update(id, command, SecurityUtils.getUserId()));
        }
        catch (IllegalArgumentException exception)
        {
            return AjaxResult.error(exception.getMessage());
        }
    }

    @PreAuthorize("@ss.hasPermi('pets:shareConfig:remove')")
    @Log(title = "分享配置", businessType = BusinessType.DELETE)
    @DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable long[] ids)
    {
        for (long id : ids)
        {
            shareConfigService.remove(id);
        }
        return AjaxResult.success();
    }
}
