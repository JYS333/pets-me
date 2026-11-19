package com.ruoyi.web.controller.petadmin;

import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.pets.domain.entity.PmPhoneWhitelist;
import com.ruoyi.pets.service.auth.PhoneWhitelistService;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;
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
 * 白名单手机号管理：小程序当前唯一手机号验证入口（手工认证）的号码维护。
 *
 * <p>管理端只展示脱敏手机号；明文既不落库也不返回。需要换号时先删除再新增。</p>
 */
@RestController
@RequestMapping("/pet-admin/phone-whitelist")
public class PhoneWhitelistAdminController extends BaseController
{
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter DATE_TIME_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final PhoneWhitelistService phoneWhitelistService;

    public PhoneWhitelistAdminController(PhoneWhitelistService phoneWhitelistService)
    {
        this.phoneWhitelistService = phoneWhitelistService;
    }

    @PreAuthorize("@ss.hasPermi('pets:phoneWhitelist:list')")
    @GetMapping("/list")
    public TableDataInfo list()
    {
        startPage();
        List<PmPhoneWhitelist> rows = phoneWhitelistService.listAll();
        return getDataTable(rows);
    }

    @PreAuthorize("@ss.hasPermi('pets:phoneWhitelist:list')")
    @GetMapping("/{id}")
    public AjaxResult getInfo(@PathVariable long id)
    {
        PmPhoneWhitelist entity = phoneWhitelistService.getById(id);
        return entity == null ? AjaxResult.error("白名单记录不存在") : AjaxResult.success(entity);
    }

    @PreAuthorize("@ss.hasPermi('pets:phoneWhitelist:add')")
    @Log(title = "白名单手机号", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody Map<String, Object> body)
    {
        try
        {
            PmPhoneWhitelist entity = phoneWhitelistService.add(
                    stringValue(body.get("phone")),
                    stringValue(body.get("remark")),
                    parseExpiresAt(body.get("expiresAt")),
                    SecurityUtils.getUserId());
            return AjaxResult.success(entity);
        }
        catch (IllegalArgumentException e)
        {
            return AjaxResult.error(e.getMessage());
        }
    }

    @PreAuthorize("@ss.hasPermi('pets:phoneWhitelist:edit')")
    @Log(title = "白名单手机号", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody Map<String, Object> body)
    {
        try
        {
            PmPhoneWhitelist entity = phoneWhitelistService.update(
                    longValue(body.get("id")),
                    body.containsKey("remark") ? stringValue(body.get("remark")) : null,
                    body.containsKey("enabled") ? Boolean.TRUE.equals(body.get("enabled")) : null,
                    parseExpiresAt(body.get("expiresAt")),
                    SecurityUtils.getUserId());
            return AjaxResult.success(entity);
        }
        catch (IllegalArgumentException e)
        {
            return AjaxResult.error(e.getMessage());
        }
    }

    @PreAuthorize("@ss.hasPermi('pets:phoneWhitelist:remove')")
    @Log(title = "白名单手机号", businessType = BusinessType.DELETE)
    @DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable long[] ids)
    {
        for (long id : ids)
        {
            phoneWhitelistService.remove(id);
        }
        return AjaxResult.success();
    }

    private String stringValue(Object value)
    {
        return value == null ? "" : value.toString().trim();
    }

    private long longValue(Object value)
    {
        if (value == null || value.toString().isBlank())
        {
            throw new IllegalArgumentException("缺少记录 ID");
        }
        try
        {
            return Long.parseLong(value.toString().trim());
        }
        catch (NumberFormatException e)
        {
            throw new IllegalArgumentException("记录 ID 不合法");
        }
    }

    /** 支持 yyyy-MM-dd、yyyy-MM-dd HH:mm:ss 或 ISO 8601；空值表示长期有效。 */
    private LocalDateTime parseExpiresAt(Object value)
    {
        String raw = stringValue(value);
        if (raw.isEmpty())
        {
            return null;
        }
        try
        {
            return LocalDateTime.parse(raw, DATE_TIME_FORMATTER);
        }
        catch (DateTimeParseException ignored)
        {
            // 继续尝试其他格式
        }
        try
        {
            return LocalDate.parse(raw, DATE_FORMATTER).atTime(23, 59, 59);
        }
        catch (DateTimeParseException ignored)
        {
            // 继续尝试其他格式
        }
        try
        {
            return LocalDateTime.parse(raw);
        }
        catch (DateTimeParseException e)
        {
            throw new IllegalArgumentException("过期时间格式应为 yyyy-MM-dd 或 yyyy-MM-dd HH:mm:ss");
        }
    }
}
