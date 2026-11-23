package com.ruoyi.front.controller.page;

import com.ruoyi.front.web.MiniApiResponse;
import com.ruoyi.pets.domain.result.PageAssetResponses.PageAssetGroup;
import com.ruoyi.pets.service.page.PageAssetService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.ArrayList;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 页面配置读取：按运营配置的 key 取图片位（首页 Banner、活动图片位等）。
 *
 * <p>匿名可读；同一个 key 可以返回一张或多张图片（Banner 轮播）。每张图片带
 * `jumpType` 与 `jumpPath`，端上按类型决定点击行为：`none` 不响应、`page` 用 `wx.navigateTo`、
 * `tab` 用 `wx.switchTab`、`webview` 用网页容器、`copy` 复制文案。
 * 分享卡片的标题与图片走 `/api/v1/share-configs`，与本接口不是同一份配置。</p>
 */
@Tag(name = "页面配置", description = "按 key 读取运营配置的页面图片位与点击跳转（匿名可读）")
@RestController
@RequestMapping("/api/v1/page-assets")
public class PageAssetController
{
    private final PageAssetService pageAssetService;

    public PageAssetController(PageAssetService pageAssetService)
    {
        this.pageAssetService = pageAssetService;
    }

    @SecurityRequirements
    @Operation(
            summary = "按 key 读取页面图片位（匿名可读）",
            description = "支持单 key（`key=home-banner`）或多 key（`keys=home-banner,activity-spring`）。"
                    + "每个 key 都以数组返回，没有配置或全部停用时为空数组；"
                    + "图片按 sortOrder、id 升序，只包含已启用的配置；"
                    + "`jumpType=none` 表示该图片不可点击，其余取值见字段说明。")
    @GetMapping
    public MiniApiResponse<List<PageAssetGroup>> list(
            @Parameter(description = "单个页面配置 key，例如 home-banner")
            @RequestParam(required = false) String key,
            @Parameter(description = "多个页面配置 key，逗号分隔，最多 20 个")
            @RequestParam(required = false) String keys)
    {
        List<String> requested = new ArrayList<>();
        if (key != null && !key.isBlank())
        {
            requested.add(key);
        }
        if (keys != null && !keys.isBlank())
        {
            // 同时接受英文/中文逗号、分号与空白分隔，避免端上拼接时格式不一致。
            for (String item : keys.split("[,，;；\\s]+"))
            {
                if (!item.isBlank())
                {
                    requested.add(item);
                }
            }
        }
        return MiniApiResponse.success(pageAssetService.resolve(requested));
    }
}
