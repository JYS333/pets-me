package com.ruoyi.web.controller.petadmin;

import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.pets.domain.result.CommunityResponses.PageResult;
import com.ruoyi.pets.domain.result.RegisteredUserView;
import com.ruoyi.pets.domain.result.UserStatusLogView;
import com.ruoyi.pets.service.admin.AdminContentService;
import com.ruoyi.pets.service.profile.RegisteredUserService;
import java.util.List;
import java.util.Map;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * 小程序用户管理：账号详情、封禁/解封、操作历史和内容查看。
 *
 * <p>手机号在服务层解密后立即脱敏，接口不返回密文或明文。封禁/解封必须填写原因，
 * 状态变更与审计日志在同一事务提交。</p>
 */
@RestController
@RequestMapping("/pet-admin/users")
public class RegisteredUserAdminController extends BaseController
{
    private final RegisteredUserService registeredUserService;
    private final AdminContentService contentService;

    public RegisteredUserAdminController(
            RegisteredUserService registeredUserService,
            AdminContentService contentService)
    {
        this.registeredUserService = registeredUserService;
        this.contentService = contentService;
    }

    @PreAuthorize("@ss.hasPermi('pets:user:list')")
    @GetMapping("/list")
    public TableDataInfo list(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) String registered,
            @RequestParam(required = false) String accountStatus,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize)
    {
        PageResult<RegisteredUserView> page = registeredUserService.page(
                keyword, city, registered, accountStatus, pageNum, pageSize);
        TableDataInfo table = new TableDataInfo();
        table.setCode(200);
        table.setMsg("查询成功");
        table.setRows(page.list());
        table.setTotal(page.total());
        return table;
    }

    @PreAuthorize("@ss.hasPermi('pets:user:list')")
    @GetMapping("/{userId}")
    public AjaxResult detail(@PathVariable long userId)
    {
        return AjaxResult.success(registeredUserService.detail(userId));
    }

    @PreAuthorize("@ss.hasPermi('pets:user:edit')")
    @Log(title = "小程序用户状态", businessType = BusinessType.UPDATE)
    @PostMapping("/{userId}/status")
    public AjaxResult updateStatus(
            @PathVariable long userId,
            @RequestBody Map<String, Object> body)
    {
        String status = body.get("status") == null ? "" : body.get("status").toString();
        String reason = body.get("reason") == null ? "" : body.get("reason").toString();
        RegisteredUserView updated = registeredUserService.updateStatus(
                userId,
                status,
                reason,
                SecurityUtils.getUserId(),
                SecurityUtils.getUsername());
        return AjaxResult.success(updated);
    }

    @PreAuthorize("@ss.hasPermi('pets:user:list')")
    @GetMapping("/{userId}/status-logs")
    public TableDataInfo statusLogs(
            @PathVariable long userId,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize)
    {
        PageResult<UserStatusLogView> page = registeredUserService.statusLogs(userId, pageNum, pageSize);
        TableDataInfo table = new TableDataInfo();
        table.setCode(200);
        table.setMsg("查询成功");
        table.setRows(page.list());
        table.setTotal(page.total());
        return table;
    }

    @PreAuthorize("@ss.hasPermi('pets:user:list')")
    @GetMapping("/{userId}/content")
    public TableDataInfo content(
            @PathVariable long userId,
            @RequestParam(defaultValue = "posts") String type)
    {
        startPage();
        List<?> rows;
        if ("posts".equalsIgnoreCase(type))
        {
            rows = contentService.postsOfUser(userId);
        }
        else if ("pets".equalsIgnoreCase(type))
        {
            rows = contentService.petsOfOwner(userId);
        }
        else
        {
            throw new IllegalArgumentException("内容类型必须为 posts 或 pets");
        }
        return getDataTable(rows);
    }
}
