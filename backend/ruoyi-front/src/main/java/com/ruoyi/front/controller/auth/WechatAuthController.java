package com.ruoyi.front.controller.auth;

import com.ruoyi.front.config.FrontTokenProperties;
import com.ruoyi.front.domain.command.WechatLoginCommand;
import com.ruoyi.front.domain.command.WechatPhoneCommand;
import com.ruoyi.front.domain.response.WechatLoginResponse;
import com.ruoyi.front.domain.response.WechatPhoneResponse;
import com.ruoyi.front.security.FrontLoginUser;
import com.ruoyi.front.security.FrontSecurityUtils;
import com.ruoyi.front.service.auth.IWechatAuthService;
import com.ruoyi.front.web.MiniApiResponse;
import com.ruoyi.pets.domain.result.CommunityResponses.Session;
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
@RestController
@RequestMapping("/api/v1/auth")
public class WechatAuthController
{
    private static final String EXPIRES_IN_HEADER = "EXPIRES-IN";

    private final IWechatAuthService authService;
    private final FrontTokenProperties tokenProperties;

    public WechatAuthController(IWechatAuthService authService, FrontTokenProperties tokenProperties)
    {
        this.authService = authService;
        this.tokenProperties = tokenProperties;
    }

    @PostMapping("/wechat/login")
    public MiniApiResponse<WechatLoginResponse> login(
            @Valid @RequestBody WechatLoginCommand command,
            HttpServletResponse response)
    {
        WechatLoginResponse result = authService.login(command);
        response.setHeader(tokenProperties.header(), "Bearer " + result.token());
        response.setHeader(EXPIRES_IN_HEADER, Long.toString(result.expiresIn()));
        return MiniApiResponse.success(result);
    }

    @PostMapping("/wechat/phone")
    public MiniApiResponse<WechatPhoneResponse> authorizePhone(
            @Valid @RequestBody WechatPhoneCommand command)
    {
        FrontLoginUser loginUser = FrontSecurityUtils.getLoginUser();
        return MiniApiResponse.success(authService.authorizePhone(loginUser.getUserId(), command));
    }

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
}
