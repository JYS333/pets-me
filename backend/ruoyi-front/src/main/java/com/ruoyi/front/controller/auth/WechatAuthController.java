package com.ruoyi.front.controller.auth;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.ruoyi.front.config.FrontTokenProperties;
import com.ruoyi.front.domain.command.ManualPhoneCommand;
import com.ruoyi.front.domain.command.WechatLoginCommand;
import com.ruoyi.front.domain.command.WechatPhoneCommand;
import com.ruoyi.front.domain.response.WechatLoginResponse;
import com.ruoyi.front.domain.response.WechatPhoneResponse;
import com.ruoyi.front.security.FrontLoginUser;
import com.ruoyi.front.security.FrontRateLimiter;
import com.ruoyi.front.security.FrontSecurityUtils;
import com.ruoyi.front.service.auth.IWechatAuthService;
import com.ruoyi.front.web.MiniApiResponse;
import com.ruoyi.pets.domain.result.CommunityResponses.Session;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import java.time.Instant;
import java.time.ZoneId;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 微信小程序认证接口。
 */
@Tag(name = "认证与会话", description = "微信登录、会话校验与手机号认证（当前使用白名单手工认证）")
@RestController
@RequestMapping("/api/v1/auth")
public class WechatAuthController
{
    private static final String EXPIRES_IN_HEADER = "EXPIRES-IN";
    private static final String MANUAL_PHONE_RATE_LIMIT_ACTION = "phone-manual";

    private final IWechatAuthService authService;
    private final FrontTokenProperties tokenProperties;
    private final FrontRateLimiter rateLimiter;

    public WechatAuthController(
            IWechatAuthService authService,
            FrontTokenProperties tokenProperties,
            FrontRateLimiter rateLimiter)
    {
        this.authService = authService;
        this.tokenProperties = tokenProperties;
        this.rateLimiter = rateLimiter;
    }

    @Operation(summary = "微信 code 登录")
    @SecurityRequirements
    @PostMapping("/wechat/login")
    public MiniApiResponse<WechatLoginResponse> login(
            @Valid @RequestBody WechatLoginCommand command,
            HttpServletRequest request,
            HttpServletResponse response)
    {
        rateLimiter.checkIp("login", clientIp(request));
        WechatLoginResponse result = authService.login(command);
        response.setHeader(tokenProperties.header(), "Bearer " + result.token());
        response.setHeader(EXPIRES_IN_HEADER, Long.toString(result.expiresIn()));
        return MiniApiResponse.success(result);
    }

    @Operation(summary = "手机号授权（微信快速认证，小程序当前暂停使用）")
    @PostMapping("/wechat/phone")
    public MiniApiResponse<WechatPhoneResponse> authorizePhone(
            @Valid @RequestBody WechatPhoneCommand command,
            HttpServletRequest request)
    {
        FrontLoginUser loginUser = FrontSecurityUtils.getLoginUser();
        return MiniApiResponse.success(
                authService.authorizePhone(loginUser.getUserId(), command, clientIp(request)));
    }

    @Operation(
            summary = "白名单手机号手工认证",
            description = """
                    当前阶段小程序唯一的手机号验证入口：用户手工填写 11 位大陆手机号。
                    服务端校验手机号格式、白名单、账号状态和手机号唯一性，白名单只保存在服务端。
                    手机号不在白名单（或入口已关闭）返回 HTTP 403 与业务码 1203；
                    手机号已被其他账号绑定返回 HTTP 409 与业务码 1205；
                    认证成功后刷新当前 Token 的手机号绑定状态，业务动作无需重新登录。""")
    @PostMapping("/wechat/phone/manual")
    public MiniApiResponse<WechatPhoneResponse> authorizePhoneManually(
            @Valid @RequestBody ManualPhoneCommand command,
            HttpServletRequest request)
    {
        FrontLoginUser loginUser = FrontSecurityUtils.getLoginUser();
        rateLimiter.checkUser(MANUAL_PHONE_RATE_LIMIT_ACTION, loginUser.getUserId());
        return MiniApiResponse.success(
                authService.authorizePhoneManually(loginUser.getUserId(), command, clientIp(request)));
    }

    @Operation(summary = "校验并恢复会话")
    @GetMapping("/session")
    public MiniApiResponse<Session> session()
    {
        FrontLoginUser loginUser = FrontSecurityUtils.getLoginUser();
        return MiniApiResponse.success(new Session(
                true,
                loginUser.isPhoneBound(),
                Instant.ofEpochMilli(loginUser.getExpireTime())
                        .atZone(ZoneId.of("Asia/Shanghai"))
                        .toOffsetDateTime()));
    }

    private String clientIp(HttpServletRequest request)
    {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank())
        {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
