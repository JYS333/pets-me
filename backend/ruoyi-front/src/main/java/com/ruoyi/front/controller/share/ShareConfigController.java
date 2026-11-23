package com.ruoyi.front.controller.share;

import com.ruoyi.front.web.MiniApiResponse;
import com.ruoyi.pets.domain.result.ShareConfigView;
import com.ruoyi.pets.service.share.ShareConfigService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 小程序固定页面分享配置。
 *
 * <p>仅用于首页、我的页等无动态内容的页面；帖子、投票、宠物和个人主页由页面字段生成。</p>
 */
@Tag(name = "分享配置", description = "固定页面分享标题、图片与站内链接")
@RestController
@RequestMapping("/api/v1/share-configs")
public class ShareConfigController
{
    private final ShareConfigService shareConfigService;

    public ShareConfigController(ShareConfigService shareConfigService)
    {
        this.shareConfigService = shareConfigService;
    }

    @Operation(
            summary = "按页面 key 查询分享配置（匿名可读）",
            description = "key 取 share-home、share-mine；配置不存在时 data 为 null，"
                    + "enabled=false 表示客户端应关闭当前页分享入口。")
    @SecurityRequirements
    @GetMapping
    public MiniApiResponse<ShareConfigView> getConfig(@RequestParam String key)
    {
        return MiniApiResponse.success(shareConfigService.getPublic(key));
    }
}
