package com.ruoyi.front.controller.auth;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.ruoyi.front.config.FrontDevLoginProperties;
import com.ruoyi.front.config.FrontTokenProperties;
import com.ruoyi.front.domain.FrontAuthErrorCode;
import com.ruoyi.front.domain.command.DevLoginCommand;
import com.ruoyi.front.domain.command.ManualPhoneCommand;
import com.ruoyi.front.domain.command.RegisterCommand;
import com.ruoyi.front.domain.command.WechatLoginCommand;
import com.ruoyi.front.domain.command.WechatPhoneCommand;
import com.ruoyi.front.domain.response.DevLoginResponse;
import com.ruoyi.front.domain.response.TokenResponse;
import com.ruoyi.front.domain.response.WechatLoginResponse;
import com.ruoyi.front.domain.response.WechatPhoneResponse;
import com.ruoyi.front.exception.MiniApiException;
import com.ruoyi.front.security.FrontLoginUser;
import com.ruoyi.front.security.FrontRateLimiter;
import com.ruoyi.front.security.FrontSecurityUtils;
import com.ruoyi.front.service.auth.IWechatAuthService;
import com.ruoyi.front.web.MiniApiResponse;
import com.ruoyi.pets.domain.result.CommunityResponses.Session;
import com.ruoyi.pets.domain.result.CommunityResponses.UserProfile;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.time.ZoneId;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 微信小程序认证接口。
 */
@Tag(name = "认证与会话", description = "微信 Token 获取、用户注册与（迁移期的）登录会话接口")
@RestController
@RequestMapping("/api/v1/auth")
public class WechatAuthController
{
    private static final String EXPIRES_IN_HEADER = "EXPIRES-IN";
    private static final String DEV_LOGIN_SECRET_HEADER = "X-Dev-Login-Secret";
    private static final String DEV_LOGIN_RATE_LIMIT_ACTION = "dev-login";
    private static final String MANUAL_PHONE_RATE_LIMIT_ACTION = "phone-manual";
    private static final String REGISTER_RATE_LIMIT_ACTION = "register";

    private final IWechatAuthService authService;
    private final FrontTokenProperties tokenProperties;
    private final FrontRateLimiter rateLimiter;
    private final FrontDevLoginProperties devLoginProperties;

    public WechatAuthController(
            IWechatAuthService authService,
            FrontTokenProperties tokenProperties,
            FrontRateLimiter rateLimiter,
            FrontDevLoginProperties devLoginProperties)
    {
        this.authService = authService;
        this.tokenProperties = tokenProperties;
        this.rateLimiter = rateLimiter;
        this.devLoginProperties = devLoginProperties;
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

    @Operation(
            summary = "获取 Token",
            description = """
                    微信 code 换取带有效期的 Token，只签发访问凭证：
                    不返回手机号绑定状态、注册状态和用户资料，这些统一从 GET /users/me 读取。
                    同一微信身份重复调用复用已有账号，不重复创建用户。""")
    @SecurityRequirements
    @PostMapping("/token")
    public MiniApiResponse<TokenResponse> token(
            @Valid @RequestBody WechatLoginCommand command,
            HttpServletRequest request,
            HttpServletResponse response)
    {
        rateLimiter.checkIp("login", clientIp(request));
        TokenResponse result = authService.token(command);
        response.setHeader(tokenProperties.header(), "Bearer " + result.token());
        response.setHeader(EXPIRES_IN_HEADER, Long.toString(result.expiresIn()));
        return MiniApiResponse.success(result);
    }

    @Operation(
            summary = "联调登录（跳过微信 code，默认关闭）",
            description = """
                    仅供接口联调与自动化验证：不请求微信 jscode2session，直接用请求体里的 openid/unionid
                    查建小程序账号并签发 Token，openid 与 unionid 会写入 pm_user（unionid 已有值时不被覆盖）。
                    入口由 front.dev-login.enabled 控制（默认 false），且调用方必须携带
                    X-Dev-Login-Secret 请求头与 front.dev-login.secret 一致；
                    入口关闭或密钥不正确时统一返回 HTTP 403 与业务码 1206。
                    日志与响应不回传 session_key，生产环境必须保持关闭。""")
    @SecurityRequirements
    @PostMapping("/dev/login")
    public MiniApiResponse<DevLoginResponse> devLogin(
            @Valid @RequestBody DevLoginCommand command,
            @RequestHeader(value = DEV_LOGIN_SECRET_HEADER, required = false) String secret,
            HttpServletRequest request,
            HttpServletResponse response)
    {
        verifyDevLoginAllowed(secret);
        rateLimiter.checkIp(DEV_LOGIN_RATE_LIMIT_ACTION, clientIp(request));
        DevLoginResponse result = authService.devLogin(command);
        response.setHeader(tokenProperties.header(), "Bearer " + result.token());
        response.setHeader(EXPIRES_IN_HEADER, Long.toString(result.expiresIn()));
        return MiniApiResponse.success(result);
    }

    @Operation(
            summary = "用户注册",
            description = """
                    当前阶段小程序唯一的注册入口：手机号必填，昵称必填，性别与城市选填。
                    服务端依次校验手机号格式、注册入口开关与白名单、账号状态、手机号唯一性，
                    写入手机号与资料后返回完整 UserProfile；已注册用户重复提交保持幂等。
                    手机号不在白名单（或注册入口已关闭）返回 HTTP 403 与业务码 1203；
                    手机号已被其他账号绑定返回 HTTP 409 与业务码 1205。""")
    @PostMapping("/register")
    public MiniApiResponse<UserProfile> register(
            @Valid @RequestBody RegisterCommand command,
            HttpServletRequest request)
    {
        FrontLoginUser loginUser = FrontSecurityUtils.getLoginUser();
        rateLimiter.checkUser(REGISTER_RATE_LIMIT_ACTION, loginUser.getUserId());
        return MiniApiResponse.success(
                authService.register(loginUser.getUserId(), command, clientIp(request)));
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
            summary = "白名单手机号手工认证（旧入口，保留兼容；新流程请用 POST /auth/register）",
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

    /**
     * 联调入口双重闸门：配置开关 + 共享密钥。
     *
     * <p>密钥为空视为未配置，一律拒绝——避免「只开开关就裸奔」的误配置。</p>
     */
    private void verifyDevLoginAllowed(String secret)
    {
        if (!devLoginProperties.isEnabled())
        {
            throw new MiniApiException(FrontAuthErrorCode.DEV_LOGIN_DISABLED,
                    "联调登录入口未开启", HttpStatus.FORBIDDEN);
        }
        String expected = devLoginProperties.getSecret();
        if (expected.isEmpty())
        {
            throw new MiniApiException(FrontAuthErrorCode.DEV_LOGIN_DISABLED,
                    "联调登录未配置密钥，已拒绝", HttpStatus.FORBIDDEN);
        }
        if (secret == null || !MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                secret.getBytes(StandardCharsets.UTF_8)))
        {
            throw new MiniApiException(FrontAuthErrorCode.DEV_LOGIN_DISABLED,
                    "联调登录密钥不正确", HttpStatus.FORBIDDEN);
        }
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
