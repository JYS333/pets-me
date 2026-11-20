package com.ruoyi.web.controller.petadmin;

import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.pets.domain.result.AdminContentResponses.AdminMedia;
import com.ruoyi.pets.domain.result.AdminContentResponses.AdminPet;
import com.ruoyi.pets.domain.result.AdminContentResponses.AdminPetDetail;
import com.ruoyi.pets.domain.result.AdminContentResponses.AdminPost;
import com.ruoyi.pets.service.admin.AdminContentService;
import com.ruoyi.pets.service.admin.AdminExportService;
import jakarta.servlet.http.HttpServletResponse;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理端内容查看与导出：帖子（含图片/作者/关联宠物/投票选项）、宠物详情、媒体文件。
 *
 * <p>写操作沿用 {@code PetCommunityAdminController}（通用资源 CRUD）与
 * {@code PetCommunityModerationController}（审核/下架）；本控制器只负责「看全、导出」。</p>
 */
@RestController
@RequestMapping("/pet-admin/content")
public class PetContentAdminController extends BaseController
{
    private final AdminContentService contentService;
    private final AdminExportService exportService;

    public PetContentAdminController(AdminContentService contentService, AdminExportService exportService)
    {
        this.contentService = contentService;
        this.exportService = exportService;
    }

    // ------------------------------------------------------------------ 帖子

    @PreAuthorize("@ss.hasPermi('pets:content:list')")
    @GetMapping("/posts")
    public TableDataInfo posts(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String reviewStatus,
            @RequestParam(required = false) String cardType,
            @RequestParam(required = false) Long provinceId)
    {
        startPage();
        List<AdminPost> rows = contentService.posts(keyword, reviewStatus, cardType, provinceId);
        return getDataTable(rows);
    }

    @PreAuthorize("@ss.hasPermi('pets:content:list')")
    @GetMapping("/posts/{postId}")
    public AjaxResult post(@PathVariable long postId)
    {
        AdminPost post = contentService.post(postId);
        return post == null ? AjaxResult.error("帖子不存在") : AjaxResult.success(post);
    }

    @PreAuthorize("@ss.hasPermi('pets:post:edit') or @ss.hasPermi('pets:content:list')")
    @Log(title = "管理端帖子", businessType = BusinessType.DELETE)
    @DeleteMapping("/posts/{postId}")
    public AjaxResult removePost(@PathVariable long postId)
    {
        contentService.deletePost(postId);
        return AjaxResult.success();
    }

    @PreAuthorize("@ss.hasPermi('pets:content:list')")
    @PostMapping("/posts/export")
    @Log(title = "帖子导出", businessType = BusinessType.EXPORT)
    public void exportPosts(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String reviewStatus,
            @RequestParam(required = false) String cardType,
            @RequestParam(required = false) Long provinceId,
            HttpServletResponse response)
    {
        ExcelUtil<com.ruoyi.pets.domain.excel.AdminContentExcel.PostRow> util =
                new ExcelUtil<>(com.ruoyi.pets.domain.excel.AdminContentExcel.PostRow.class);
        util.exportExcel(response, exportService.posts(keyword, reviewStatus, cardType, provinceId), "帖子数据");
    }

    // ------------------------------------------------------------------ 宠物

    @PreAuthorize("@ss.hasPermi('pets:content:list')")
    @GetMapping("/pets")
    public TableDataInfo pets(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String visibility,
            @RequestParam(required = false) String status)
    {
        startPage();
        List<AdminPet> rows = contentService.pets(keyword, visibility, status);
        return getDataTable(rows);
    }

    @PreAuthorize("@ss.hasPermi('pets:content:list')")
    @GetMapping("/pets/{petId}")
    public AjaxResult pet(@PathVariable long petId)
    {
        AdminPetDetail detail = contentService.petDetail(petId);
        return detail == null ? AjaxResult.error("宠物不存在") : AjaxResult.success(detail);
    }

    @PreAuthorize("@ss.hasPermi('pets:content:list')")
    @PostMapping("/pets/export")
    @Log(title = "宠物导出", businessType = BusinessType.EXPORT)
    public void exportPets(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String visibility,
            @RequestParam(required = false) String status,
            HttpServletResponse response)
    {
        ExcelUtil<com.ruoyi.pets.domain.excel.AdminContentExcel.PetRow> util =
                new ExcelUtil<>(com.ruoyi.pets.domain.excel.AdminContentExcel.PetRow.class);
        util.exportExcel(response, exportService.pets(keyword, visibility, status), "宠物档案");
    }

    // ------------------------------------------------------------------ 投票

    @PreAuthorize("@ss.hasPermi('pets:content:list')")
    @PostMapping("/votes/export")
    @Log(title = "投票导出", businessType = BusinessType.EXPORT)
    public void exportVotes(HttpServletResponse response)
    {
        ExcelUtil<com.ruoyi.pets.domain.excel.AdminContentExcel.VoteRow> util =
                new ExcelUtil<>(com.ruoyi.pets.domain.excel.AdminContentExcel.VoteRow.class);
        util.exportExcel(response, exportService.votes(), "投票数据");
    }

    // ------------------------------------------------------------------ 媒体

    @PreAuthorize("@ss.hasPermi('pets:content:list')")
    @GetMapping("/media")
    public TableDataInfo media(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String mime)
    {
        startPage();
        List<AdminMedia> rows = contentService.media(status, mime);
        return getDataTable(rows);
    }

    @PreAuthorize("@ss.hasPermi('pets:content:list')")
    @PostMapping("/media/export")
    @Log(title = "媒体导出", businessType = BusinessType.EXPORT)
    public void exportMedia(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String mime,
            HttpServletResponse response)
    {
        ExcelUtil<com.ruoyi.pets.domain.excel.AdminContentExcel.MediaRow> util =
                new ExcelUtil<>(com.ruoyi.pets.domain.excel.AdminContentExcel.MediaRow.class);
        util.exportExcel(response, exportService.media(status, mime), "媒体文件");
    }

    // ------------------------------------------------------- 审核 / 举报导出

    @PreAuthorize("@ss.hasPermi('pets:audit:list')")
    @PostMapping("/audit-tasks/export")
    @Log(title = "审核任务导出", businessType = BusinessType.EXPORT)
    public void exportAuditTasks(
            @RequestParam(required = false) String machineStatus,
            @RequestParam(required = false) String humanStatus,
            HttpServletResponse response)
    {
        ExcelUtil<com.ruoyi.pets.domain.excel.AdminContentExcel.AuditTaskRow> util =
                new ExcelUtil<>(com.ruoyi.pets.domain.excel.AdminContentExcel.AuditTaskRow.class);
        util.exportExcel(response, exportService.auditTasks(machineStatus, humanStatus), "审核任务");
    }

    @PreAuthorize("@ss.hasPermi('pets:audit:list')")
    @PostMapping("/reports/export")
    @Log(title = "举报导出", businessType = BusinessType.EXPORT)
    public void exportReports(@RequestParam(required = false) String status, HttpServletResponse response)
    {
        ExcelUtil<com.ruoyi.pets.domain.excel.AdminContentExcel.ReportRow> util =
                new ExcelUtil<>(com.ruoyi.pets.domain.excel.AdminContentExcel.ReportRow.class);
        util.exportExcel(response, exportService.reports(status), "举报数据");
    }

    @PreAuthorize("@ss.hasPermi('pets:user:list')")
    @PostMapping("/registered-users/export")
    @Log(title = "注册用户导出", businessType = BusinessType.EXPORT)
    public void exportRegisteredUsers(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) String registered,
            @RequestParam(required = false) String accountStatus,
            HttpServletResponse response)
    {
        ExcelUtil<com.ruoyi.pets.domain.excel.AdminContentExcel.RegisteredUserRow> util =
                new ExcelUtil<>(com.ruoyi.pets.domain.excel.AdminContentExcel.RegisteredUserRow.class);
        util.exportExcel(response,
                exportService.registeredUsers(keyword, city, registered, accountStatus), "注册用户");
    }

    @PreAuthorize("@ss.hasPermi('pets:region:list')")
    @PostMapping("/regions/export")
    @Log(title = "省市区导出", businessType = BusinessType.EXPORT)
    public void exportRegions(
            @RequestParam(required = false) Integer level,
            @RequestParam(required = false) Long parentId,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Boolean enabled,
            HttpServletResponse response)
    {
        ExcelUtil<com.ruoyi.pets.domain.excel.AdminContentExcel.RegionRow> util =
                new ExcelUtil<>(com.ruoyi.pets.domain.excel.AdminContentExcel.RegionRow.class);
        util.exportExcel(response, exportService.regions(level, parentId, keyword, enabled), "省市区");
    }

    @PreAuthorize("@ss.hasPermi('pets:phoneWhitelist:list')")
    @PostMapping("/phone-whitelist/export")
    @Log(title = "手机号白名单导出", businessType = BusinessType.EXPORT)
    public void exportPhoneWhitelist(HttpServletResponse response)
    {
        ExcelUtil<com.ruoyi.pets.domain.excel.AdminContentExcel.PhoneWhitelistRow> util =
                new ExcelUtil<>(com.ruoyi.pets.domain.excel.AdminContentExcel.PhoneWhitelistRow.class);
        util.exportExcel(response, exportService.phoneWhitelist(), "手机号白名单");
    }
}
