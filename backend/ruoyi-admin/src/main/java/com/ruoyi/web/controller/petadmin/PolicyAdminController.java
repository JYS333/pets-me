package com.ruoyi.web.controller.petadmin;

import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.pets.domain.command.PolicyCommand;
import com.ruoyi.pets.domain.result.CommunityResponses.PageResult;
import com.ruoyi.pets.domain.result.PolicyResponses.AdminPolicy;
import com.ruoyi.pets.service.policy.PolicyService;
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
 * 管理端协议配置：隐私协议、社区内容规范、免责声明等（契约 §5.41）。
 *
 * <p>关键字是稳定标识，创建后不可修改；`privacy` 不允许删除且必须保持启用。
 * 正文由服务端按白名单过滤后再入库，小程序 `rich-text` 直接渲染。</p>
 */
@RestController
@RequestMapping("/pet-admin/policies")
public class PolicyAdminController extends BaseController
{
    private final PolicyService policyService;

    public PolicyAdminController(PolicyService policyService)
    {
        this.policyService = policyService;
    }

    @PreAuthorize("@ss.hasPermi('pets:policy:list')")
    @GetMapping("/list")
    public TableDataInfo list(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String title,
            @RequestParam(required = false) Boolean enabled,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize)
    {
        PageResult<AdminPolicy> page = policyService.list(keyword, title, enabled, pageNum, pageSize);
        TableDataInfo table = new TableDataInfo();
        table.setCode(200);
        table.setMsg("查询成功");
        table.setRows(page.list());
        table.setTotal(page.total());
        return table;
    }

    @PreAuthorize("@ss.hasPermi('pets:policy:list')")
    @GetMapping("/keywords")
    public AjaxResult keywords()
    {
        return AjaxResult.success(policyService.keywords());
    }

    @PreAuthorize("@ss.hasPermi('pets:policy:list')")
    @GetMapping("/{keyword}")
    public AjaxResult getInfo(@PathVariable String keyword)
    {
        return AjaxResult.success(policyService.getAdmin(keyword));
    }

    @PreAuthorize("@ss.hasPermi('pets:policy:add')")
    @Log(title = "协议配置", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody PolicyCommand command)
    {
        return AjaxResult.success(policyService.create(command, SecurityUtils.getUserId()));
    }

    @PreAuthorize("@ss.hasPermi('pets:policy:edit')")
    @Log(title = "协议配置", businessType = BusinessType.UPDATE)
    @PutMapping("/{keyword}")
    public AjaxResult edit(@PathVariable String keyword, @RequestBody PolicyCommand command)
    {
        return AjaxResult.success(policyService.update(keyword, command, SecurityUtils.getUserId()));
    }

    @PreAuthorize("@ss.hasPermi('pets:policy:remove')")
    @Log(title = "协议配置", businessType = BusinessType.DELETE)
    @DeleteMapping("/{keyword}")
    public AjaxResult remove(@PathVariable String keyword)
    {
        policyService.remove(keyword);
        return AjaxResult.success();
    }
}
