package com.ruoyi.front.controller.policy;

import com.ruoyi.front.web.MiniApiResponse;
import com.ruoyi.pets.domain.result.PolicyResponses.PolicyDetail;
import com.ruoyi.pets.domain.result.PolicyResponses.PolicySummary;
import com.ruoyi.pets.service.policy.PolicyService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 小程序协议与规范（契约 §5.41）。
 *
 * <p>设置页「协议与规范」只调用列表接口生成入口，详情页按路由参数 `keyword` 直接调详情接口，
 * 不从列表反查；两者都匿名可读。</p>
 */
@Tag(name = "协议规范", description = "隐私协议、社区内容规范、免责声明等（匿名可读）")
@RestController
@RequestMapping("/api/v1/policies")
public class PolicyController
{
    private final PolicyService policyService;

    public PolicyController(PolicyService policyService)
    {
        this.policyService = policyService;
    }

    @Operation(
            summary = "协议列表（匿名可读）",
            description = "只返回已启用协议，按 `sortOrder`、`keyword` 升序；没有配置时返回空数组。")
    @SecurityRequirements
    @GetMapping
    public MiniApiResponse<List<PolicySummary>> list()
    {
        return MiniApiResponse.success(policyService.listPublic());
    }

    @Operation(
            summary = "协议详情（匿名可读）",
            description = "`keyword` 使用 URL 编码；`content` 为已按白名单过滤的 HTML，可直接交给 rich-text。"
                    + "未找到或已停用返回 HTTP 404、`code=2008`。")
    @SecurityRequirements
    @GetMapping("/{keyword}")
    public MiniApiResponse<PolicyDetail> detail(
            @Parameter(description = "稳定协议关键字，例如 privacy")
            @PathVariable String keyword)
    {
        return MiniApiResponse.success(policyService.getPublic(keyword));
    }
}
