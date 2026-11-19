package com.ruoyi.front.controller.auth;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.ruoyi.front.config.FrontTokenProperties;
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
@Tag(name = "认证与会话", description = "微信登录、会话校验与手机号授权")
@RestController
@RequestMapping("/api/v1/auth")
public class WechatAuthController
{
    private static final String EXPIRES_IN_HEADER = "EXPIRES-IN";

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

    @Operation(summary = "手机号授权")
    @PostMapping("/wechat/phone")
    public MiniApiResponse<WechatPhoneResponse> authorizePhone(
            @Valid @RequestBody WechatPhoneCommand command)
    {
        FrontLoginUser loginUser = FrontSecurityUtils.getLoginUser();
        return MiniApiResponse.success(authService.authorizePhone(loginUser.getUserId(), command));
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
