package com.ruoyi.web.controller.petadmin;

import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.pets.domain.result.CommunityResponses.MediaView;
import com.ruoyi.pets.domain.result.CommunityResponses.PageResult;
import com.ruoyi.pets.domain.result.PageAssetResponses.AdminPageAsset;
import com.ruoyi.pets.service.media.MediaStorageService;
import com.ruoyi.pets.service.page.PageAssetService;
import java.util.Arrays;
import java.util.List;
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
import org.springframework.web.multipart.MultipartFile;

/**
 * 页面配置：按 key 组织的运营图片位（首页 Banner、活动图片位等），每张图片可配置点击跳转。
 *
 * <p>图片先走 `POST /pet-admin/page-assets/upload` 上传（服务端重编码并写 `media_files`），
 * 再用返回的 `fileId` 建配置；地址与宽高一律来自服务端解析结果，不接收客户端传值。</p>
 *
 * <p>分享卡片（标题、分享图、站内链接）是另一个功能，见 `/pet-admin/share-configs`。</p>
 */
@RestController
@RequestMapping("/pet-admin/page-assets")
public class PageAssetAdminController extends BaseController
{
    private final PageAssetService pageAssetService;
    private final MediaStorageService mediaStorageService;

    public PageAssetAdminController(PageAssetService pageAssetService, MediaStorageService mediaStorageService)
    {
        this.pageAssetService = pageAssetService;
        this.mediaStorageService = mediaStorageService;
    }

    @PreAuthorize("@ss.hasPermi('pets:pageAsset:list')")
    @GetMapping("/list")
    public TableDataInfo list(
            @RequestParam(required = false) String assetKey,
            @RequestParam(required = false) Boolean enabled,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize)
    {
        PageResult<AdminPageAsset> page = pageAssetService.list(assetKey, enabled, keyword, pageNum, pageSize);
        TableDataInfo table = new TableDataInfo();
        table.setCode(200);
        table.setMsg("查询成功");
        table.setRows(page.list());
        table.setTotal(page.total());
        return table;
    }

    @PreAuthorize("@ss.hasPermi('pets:pageAsset:list')")
    @GetMapping("/keys")
    public AjaxResult keys()
    {
        return AjaxResult.success(pageAssetService.keySummaries());
    }

    @PreAuthorize("@ss.hasPermi('pets:pageAsset:list')")
    @GetMapping("/{id}")
    public AjaxResult getInfo(@PathVariable long id)
    {
        return AjaxResult.success(pageAssetService.get(id));
    }

    @PreAuthorize("@ss.hasPermi('pets:pageAsset:add')")
    @Log(title = "页面配置", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody PageAssetForm form)
    {
        return AjaxResult.success(pageAssetService.add(
                SecurityUtils.getUserId(),
                form.assetKey(),
                form.fileId(),
                form.title(),
                form.sortOrder(),
                form.enabled(),
                form.jumpType(),
                form.jumpPath(),
                form.remark()));
    }

    @PreAuthorize("@ss.hasPermi('pets:pageAsset:edit')")
    @Log(title = "页面配置", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody PageAssetEditForm form)
    {
        return AjaxResult.success(pageAssetService.update(
                SecurityUtils.getUserId(),
                form.id(),
                form.assetKey(),
                form.title(),
                form.sortOrder(),
                form.enabled(),
                form.jumpType(),
                form.jumpPath(),
                form.remark()));
    }

    @PreAuthorize("@ss.hasPermi('pets:pageAsset:remove')")
    @Log(title = "页面配置", businessType = BusinessType.DELETE)
    @DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids)
    {
        int removed = pageAssetService.delete(Arrays.asList(ids));
        return AjaxResult.success("已删除 " + removed + " 条配置", removed);
    }

    /** 上传页面图片：复用小程序媒体管线（类型/像素校验、服务端重编码），返回 fileId 与尺寸。 */
    @PreAuthorize("@ss.hasPermi('pets:pageAsset:upload')")
    @Log(title = "页面配置", businessType = BusinessType.INSERT)
    @PostMapping("/upload")
    public AjaxResult upload(@RequestParam("file") MultipartFile file)
    {
        MediaView view = mediaStorageService.upload(SecurityUtils.getUserId(), file);
        return AjaxResult.success(view);
    }

    /**
     * 新增请求体。
     *
     * @param jumpType 点击跳转方式：none|page|tab|webview|copy，空按 none
     * @param jumpPath 点击跳转目标：page/tab 站内页面路径、webview http(s) 地址、copy 复制文案
     */
    public record PageAssetForm(
            String assetKey,
            String fileId,
            String title,
            Integer sortOrder,
            Boolean enabled,
            String jumpType,
            String jumpPath,
            String remark)
    {
    }

    /**
     * 修改请求体（不支持换图，换图请删除后重新上传）。
     *
     * @param jumpType 不传保持原值；改成 none 会同时清空 jumpPath
     * @param jumpPath 不传保持原值
     */
    public record PageAssetEditForm(
            long id,
            String assetKey,
            String title,
            Integer sortOrder,
            Boolean enabled,
            String jumpType,
            String jumpPath,
            String remark)
    {
    }
}
