package com.ruoyi.front.controller.user;

import com.ruoyi.front.security.FrontSecurityUtils;
import com.ruoyi.front.web.MiniApiResponse;
import com.ruoyi.pets.domain.result.UserSettingView;
import com.ruoyi.pets.service.setting.UserSettingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 小程序用户可扩展设置（契约 §5.4.1）。
 *
 * <p>独立资源，避免把主题解析细节塞进 `UserProfile`；后续偏好继续在同一接口扩展。
 * 需要有效 Token；服务端只保存稳定主题键，颜色值由前端令牌包负责。</p>
 */
@Tag(name = "用户设置", description = "当前用户的主题等可扩展偏好")
@RestController
@RequestMapping("/api/v1/users/me/settings")
public class UserSettingController
{
    private final UserSettingService userSettingService;

    public UserSettingController(UserSettingService userSettingService)
    {
        this.userSettingService = userSettingService;
    }

    @Operation(
            summary = "获取当前用户设置",
            description = "返回主题稳定键；`themeKey=null` 表示用户尚未在服务端选择，客户端保留本地主题。")
    @GetMapping
    public MiniApiResponse<UserSettingView> get()
    {
        return MiniApiResponse.success(
                userSettingService.get(FrontSecurityUtils.getLoginUser().getUserId()));
    }

    @Operation(
            summary = "部分更新当前用户设置",
            description = "`themeKey` 缺省表示不改主题；传空字符串表示清空服务端选择。"
                    + "当前可写入主题键：theme-01、theme-02、theme-03、theme-09；"
                    + "未登记或未开放的键返回 HTTP 400、`code=1005`。")
    @PatchMapping
    public MiniApiResponse<UserSettingView> update(@RequestBody UpdateSettingCommand command)
    {
        return MiniApiResponse.success(userSettingService.update(
                FrontSecurityUtils.getLoginUser().getUserId(),
                command == null ? null : command.themeKey()));
    }

    /**
     * 部分更新请求体。
     *
     * @param themeKey 主题稳定键；null 表示不变，空串表示清空
     */
    public record UpdateSettingCommand(String themeKey)
    {
    }
}
