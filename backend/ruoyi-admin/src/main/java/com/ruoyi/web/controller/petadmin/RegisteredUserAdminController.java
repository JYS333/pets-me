package com.ruoyi.web.controller.petadmin;

import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.pets.domain.result.CommunityResponses.PageResult;
import com.ruoyi.pets.domain.result.RegisteredUserView;
import com.ruoyi.pets.service.profile.RegisteredUserService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 注册用户查看：小程序手机号注册落库后的用户信息（脱敏手机号、昵称、性别、城市、注册时间）。
 *
 * <p>只读接口。手机号在服务层解密后立即脱敏，接口不返回密文或明文。</p>
 */
@RestController
@RequestMapping("/pet-admin/users")
public class RegisteredUserAdminController extends BaseController
{
    private final RegisteredUserService registeredUserService;

    public RegisteredUserAdminController(RegisteredUserService registeredUserService)
    {
        this.registeredUserService = registeredUserService;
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
}
