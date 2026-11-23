package com.ruoyi.front.service.auth;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.ruoyi.api.wechat.WechatMiniProgramApi;
import com.ruoyi.api.wechat.model.WechatCodeSession;
import com.ruoyi.api.wechat.model.WechatPhoneInfo;
import com.ruoyi.front.config.FrontDevLoginProperties;
import com.ruoyi.front.domain.FrontAuthErrorCode;
import com.ruoyi.front.domain.PhoneAuthChannel;
import com.ruoyi.front.domain.PhoneAuthResult;
import com.ruoyi.front.domain.command.DevLoginCommand;
import com.ruoyi.front.domain.command.ManualPhoneCommand;
import com.ruoyi.front.domain.command.RegisterCommand;
import com.ruoyi.front.domain.command.WechatLoginCommand;
import com.ruoyi.front.domain.command.WechatPhoneCommand;
import com.ruoyi.front.domain.entity.PmUser;
import com.ruoyi.front.domain.entity.PmUserPhone;
import com.ruoyi.front.domain.response.DevLoginResponse;
import com.ruoyi.front.domain.response.TokenResponse;
import com.ruoyi.front.domain.response.WechatLoginResponse;
import com.ruoyi.front.domain.response.WechatPhoneResponse;
import com.ruoyi.front.exception.MiniApiException;
import com.ruoyi.front.mapper.PmUserMapper;
import com.ruoyi.front.mapper.PmUserPhoneMapper;
import com.ruoyi.front.security.FrontLoginUser;
import com.ruoyi.front.security.FrontSecurityUtils;
import com.ruoyi.front.security.IMiniProgramTokenService;
import com.ruoyi.front.security.ManualPhoneWhitelist;
import com.ruoyi.front.security.MiniProgramToken;
import com.ruoyi.pets.security.PhoneCryptoService;
import com.ruoyi.pets.security.PhoneEncryptionResult;
import com.ruoyi.pets.domain.result.CommunityResponses.UserProfile;
import com.ruoyi.pets.service.profile.ProfileService;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

/**
 * 微信小程序登录与手机号授权实现。
 *
 * <p>当前阶段小程序唯一的手机号验证入口是 {@link #authorizePhoneManually}：用户手工填写
 * 11 位大陆手机号，服务端依次校验格式、白名单、账号状态和手机号唯一性。微信手机号快速认证
 * （{@link #authorizePhone}）的代码保留，小程序侧暂停使用。</p>
 */
@Service
public class WechatAuthServiceImpl implements IWechatAuthService
{
    private static final Logger LOG = LoggerFactory.getLogger(WechatAuthServiceImpl.class);
    private static final int USER_STATUS_NORMAL = 0;
    private static final String COUNTRY_CODE_CN = "86";
    private static final Pattern MAINLAND_PHONE = Pattern.compile(ManualPhoneCommand.MAINLAND_PHONE_PATTERN);
    private static final String PHONE_NOT_ALLOWED_MESSAGE = "手机号不在白名单内，请联系管理员开通";
    private static final String PHONE_TAKEN_MESSAGE = "该手机号已被其他账号绑定";
    private static final DateTimeFormatter RESPONSE_TIME_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final String REGISTRATION_STATUS_REGISTERED = "registered";

    private final WechatMiniProgramApi wechatApi;
    private final PmUserMapper userMapper;
    private final PmUserPhoneMapper userPhoneMapper;
    private final IMiniProgramTokenService tokenService;
    private final PhoneCryptoService phoneCryptoService;
    private final ProfileService profileService;
    private final ManualPhoneWhitelist manualPhoneWhitelist;
    private final PhoneAuthAuditService phoneAuthAuditService;
    private final FrontDevLoginProperties devLoginProperties;

    public WechatAuthServiceImpl(
            WechatMiniProgramApi wechatApi,
            PmUserMapper userMapper,
            PmUserPhoneMapper userPhoneMapper,
            IMiniProgramTokenService tokenService,
            PhoneCryptoService phoneCryptoService,
            ProfileService profileService,
            ManualPhoneWhitelist manualPhoneWhitelist,
            PhoneAuthAuditService phoneAuthAuditService,
            FrontDevLoginProperties devLoginProperties)
    {
        this.wechatApi = wechatApi;
        this.userMapper = userMapper;
        this.userPhoneMapper = userPhoneMapper;
        this.tokenService = tokenService;
        this.phoneCryptoService = phoneCryptoService;
        this.profileService = profileService;
        this.manualPhoneWhitelist = manualPhoneWhitelist;
        this.phoneAuthAuditService = phoneAuthAuditService;
        this.devLoginProperties = devLoginProperties;
    }

    @Override
    public WechatLoginResponse login(WechatLoginCommand command)
    {
        TokenIssued issued = issueToken(command);
        return new WechatLoginResponse(
                issued.token().value(), "Bearer", issued.expiresIn(), issued.phoneBound());
    }

    /** 登录与 Token 接口共用的身份识别与签发流程。 */
    private TokenIssued issueToken(WechatLoginCommand command)
    {
        WechatCodeSession session = wechatApi.codeToSession(command.code());
        return issueToken(session.appId(), session.openid(), session.unionid());
    }

    /**
     * 按微信身份查建账号并签发 Token；微信 code 登录与联调登录共用。
     *
     * @param appId 小程序 AppID
     * @param openid 小程序 openid
     * @param unionid 微信开放平台 unionid，可空
     * @return 签发结果，含是否新建账号
     */
    private TokenIssued issueToken(String appId, String openid, String unionid)
    {
        PmUser user = findByAppIdAndOpenId(appId, openid);
        boolean created = false;
        if (user == null)
        {
            user = createUser(appId, openid, unionid);
            created = true;
        }
        else
        {
            syncUnionid(user, unionid);
        }

        if (user.getStatus() == null || user.getStatus() != USER_STATUS_NORMAL)
        {
            throw new MiniApiException(FrontAuthErrorCode.ACCOUNT_DISABLED, "账号已被禁用", HttpStatus.FORBIDDEN);
        }

        boolean phoneBound = userPhoneMapper.selectCount(
                new LambdaQueryWrapper<PmUserPhone>().eq(PmUserPhone::getUserId, user.getId())) > 0;
        FrontLoginUser loginUser = new FrontLoginUser();
        loginUser.setUserId(user.getId());
        loginUser.setAppId(user.getAppId());
        loginUser.setPhoneBound(phoneBound);
        loginUser.setStatus(user.getStatus());
        MiniProgramToken token = tokenService.issue(loginUser);
        updateLastLoginAt(user.getId());
        profileService.ensureProfile(user.getId());

        long expiresIn = Math.max(1L, Duration.between(Instant.now(), token.expiresAt()).toSeconds());
        return new TokenIssued(token, expiresIn, phoneBound, user, created);
    }

    /**
     * 补齐 unionid：本地为空时写入，与本地已有值不同时只告警不覆盖。
     *
     * <p>微信设计约定见 {@code docs/2026/wechat-mini-program-auth/2026-11-12-wechat-mini-program-auth-design.md}：
     * unionid 是辅助标识，冲突不能静默覆盖。</p>
     */
    private void syncUnionid(PmUser user, String unionid)
    {
        if (isBlank(unionid))
        {
            return;
        }
        if (isBlank(user.getUnionid()))
        {
            userMapper.update(null, new LambdaUpdateWrapper<PmUser>()
                    .eq(PmUser::getId, user.getId())
                    .isNull(PmUser::getUnionid)
                    .set(PmUser::getUnionid, unionid));
            user.setUnionid(unionid);
            return;
        }
        if (!unionid.equals(user.getUnionid()))
        {
            LOG.warn("微信返回的 unionid 与本地不一致，保持本地值, userId={}", user.getId());
        }
    }

    /** Token 签发结果。 */
    private record TokenIssued(
            MiniProgramToken token,
            long expiresIn,
            boolean phoneBound,
            PmUser user,
            boolean created)
    {
    }

    /** 是否已完成注册：有手机号或有注册时间都视为已注册（兼容历史数据）。 */
    private boolean isRegistered(long userId)
    {
        UserProfile profile = profileService.getMe(userId);
        return profile != null && REGISTRATION_STATUS_REGISTERED.equals(profile.registrationStatus());
    }

    /** 注册手机号规范化：去首尾空白后必须命中大陆 11 位手机号规则。 */
    private String normalizeRegisterPhone(long userId, RegisterCommand command, String clientIp)
    {
        String raw = command == null || command.phone() == null ? "" : command.phone().trim();
        if (!MAINLAND_PHONE.matcher(raw).matches())
        {
            phoneAuthAuditService.record(userId, PhoneAuthChannel.REGISTER, COUNTRY_CODE_CN, raw,
                    PhoneAuthResult.INVALID_FORMAT, "请输入正确的11位大陆手机号", clientIp);
            throw new MiniApiException(FrontAuthErrorCode.INVALID_ARGUMENT,
                    "请输入正确的11位大陆手机号", HttpStatus.BAD_REQUEST);
        }
        return raw;
    }

    @Override
    public TokenResponse token(WechatLoginCommand command)
    {
        TokenIssued issued = issueToken(command);
        return new TokenResponse(issued.token().value(), "Bearer", issued.expiresIn(),
                Instant.ofEpochMilli(issued.token().expiresAt().toEpochMilli())
                        .atZone(ZoneId.of("Asia/Shanghai"))
                        .toOffsetDateTime()
                        .toString());
    }

    @Override
    public DevLoginResponse devLogin(DevLoginCommand command)
    {
        if (!devLoginProperties.isEnabled())
        {
            throw new MiniApiException(FrontAuthErrorCode.DEV_LOGIN_DISABLED,
                    "联调登录入口未开启", HttpStatus.FORBIDDEN);
        }
        String appId = command.appId() == null || command.appId().isBlank()
                ? devLoginProperties.getAppId()
                : command.appId().trim();
        if (appId.isEmpty())
        {
            throw new MiniApiException(FrontAuthErrorCode.INVALID_ARGUMENT,
                    "联调登录缺少小程序 AppID 配置", HttpStatus.BAD_REQUEST);
        }
        String openid = command.openid().trim();
        String unionid = isBlank(command.unionid()) ? null : command.unionid().trim();
        if (!devLoginProperties.isAllowCreate() && findByAppIdAndOpenId(appId, openid) == null)
        {
            throw new MiniApiException(FrontAuthErrorCode.INVALID_ARGUMENT,
                    "该 openid 尚未注册，联调入口已禁止自动建号", HttpStatus.NOT_FOUND);
        }

        TokenIssued issued = issueToken(appId, openid, unionid);
        MiniProgramToken token = issued.token();
        return new DevLoginResponse(
                token.value(),
                "Bearer",
                issued.expiresIn(),
                Instant.ofEpochMilli(token.expiresAt().toEpochMilli())
                        .atZone(ZoneId.of("Asia/Shanghai"))
                        .toOffsetDateTime()
                        .toString(),
                Long.toString(issued.user().getId()),
                issued.user().getAppId(),
                openid,
                issued.user().getUnionid() == null ? "" : issued.user().getUnionid(),
                issued.created());
    }

    @Override
    public UserProfile register(long userId, RegisterCommand command, String clientIp)
    {
        // 已注册用户重复提交保持幂等：直接返回当前资料，不重复写库
        if (isRegistered(userId))
        {
            return profileService.getMe(userId);
        }
        String phone = normalizeRegisterPhone(userId, command, clientIp);
        if (!manualPhoneWhitelist.isEnabled())
        {
            phoneAuthAuditService.record(userId, PhoneAuthChannel.REGISTER, COUNTRY_CODE_CN, phone,
                    PhoneAuthResult.MANUAL_DISABLED, PHONE_NOT_ALLOWED_MESSAGE, clientIp);
            throw new MiniApiException(FrontAuthErrorCode.MANUAL_PHONE_NOT_ALLOWED,
                    PHONE_NOT_ALLOWED_MESSAGE, HttpStatus.FORBIDDEN);
        }
        if (!manualPhoneWhitelist.isAllowed(phone))
        {
            phoneAuthAuditService.record(userId, PhoneAuthChannel.REGISTER, COUNTRY_CODE_CN, phone,
                    PhoneAuthResult.NOT_WHITELISTED, PHONE_NOT_ALLOWED_MESSAGE, clientIp);
            throw new MiniApiException(FrontAuthErrorCode.MANUAL_PHONE_NOT_ALLOWED,
                    PHONE_NOT_ALLOWED_MESSAGE, HttpStatus.FORBIDDEN);
        }
        requireActiveUser(userId, phone, PhoneAuthChannel.REGISTER, clientIp);
        try
        {
            bindPhone(userId, COUNTRY_CODE_CN, phone, PhoneAuthChannel.REGISTER, clientIp);
            return profileService.completeRegistration(
                    userId, command.nickname(), command.gender(), command.city());
        }
        catch (MiniApiException e)
        {
            // 具体失败点（手机号被占用、账号状态等）已在各自分支记录审计
            throw e;
        }
        catch (RuntimeException e)
        {
            phoneAuthAuditService.record(userId, PhoneAuthChannel.REGISTER, COUNTRY_CODE_CN, phone,
                    PhoneAuthResult.ERROR, "注册失败", clientIp);
            LOG.error("用户注册失败, userId={}", userId, e);
            throw e;
        }
    }

    @Override
    public WechatPhoneResponse authorizePhone(long userId, WechatPhoneCommand command, String clientIp)
    {
        WechatPhoneInfo phoneInfo = wechatApi.getPhoneNumber(command.code());
        String countryCode = normalizeCountryCode(phoneInfo.countryCode());
        String phone = normalizePhone(countryCode, phoneInfo);
        return bindPhone(userId, countryCode, phone, PhoneAuthChannel.WECHAT, clientIp);
    }

    @Override
    public WechatPhoneResponse authorizePhoneManually(long userId, ManualPhoneCommand command, String clientIp)
    {
        String phone = normalizeManualPhone(userId, command, clientIp);
        if (!manualPhoneWhitelist.isEnabled())
        {
            phoneAuthAuditService.record(userId, PhoneAuthChannel.MANUAL, COUNTRY_CODE_CN, phone,
                    PhoneAuthResult.MANUAL_DISABLED, PHONE_NOT_ALLOWED_MESSAGE, clientIp);
            throw new MiniApiException(FrontAuthErrorCode.MANUAL_PHONE_NOT_ALLOWED,
                    PHONE_NOT_ALLOWED_MESSAGE, HttpStatus.FORBIDDEN);
        }
        if (!manualPhoneWhitelist.isAllowed(phone))
        {
            phoneAuthAuditService.record(userId, PhoneAuthChannel.MANUAL, COUNTRY_CODE_CN, phone,
                    PhoneAuthResult.NOT_WHITELISTED, PHONE_NOT_ALLOWED_MESSAGE, clientIp);
            throw new MiniApiException(FrontAuthErrorCode.MANUAL_PHONE_NOT_ALLOWED,
                    PHONE_NOT_ALLOWED_MESSAGE, HttpStatus.FORBIDDEN);
        }
        requireActiveUser(userId, phone, clientIp);
        try
        {
            return bindPhone(userId, COUNTRY_CODE_CN, phone, PhoneAuthChannel.MANUAL, clientIp);
        }
        catch (MiniApiException e)
        {
            // 具体失败点（手机号被占用、账号状态等）已在各自分支记录审计
            throw e;
        }
        catch (RuntimeException e)
        {
            phoneAuthAuditService.record(userId, PhoneAuthChannel.MANUAL, COUNTRY_CODE_CN, phone,
                    PhoneAuthResult.ERROR, "手机号认证失败", clientIp);
            LOG.error("白名单手机号手工认证失败, userId={}", userId, e);
            throw e;
        }
    }

    /**
     * 绑定手机号：唯一性校验 + 幂等写入 + 登录态刷新 + 成功审计。
     */
    private WechatPhoneResponse bindPhone(
            long userId,
            String countryCode,
            String phone,
            PhoneAuthChannel channel,
            String clientIp)
    {
        PhoneEncryptionResult encrypted = phoneCryptoService.encrypt(countryCode, phone);
        PmUserPhone holder = userPhoneMapper.selectOne(new LambdaQueryWrapper<PmUserPhone>()
                .eq(PmUserPhone::getPhoneHash, encrypted.hash())
                .last("LIMIT 1"));
        if (holder != null && !holder.getUserId().equals(userId))
        {
            phoneAuthAuditService.record(userId, channel, countryCode, phone,
                    PhoneAuthResult.PHONE_TAKEN, PHONE_TAKEN_MESSAGE, clientIp);
            throw new MiniApiException(FrontAuthErrorCode.PHONE_ALREADY_BOUND,
                    PHONE_TAKEN_MESSAGE, HttpStatus.CONFLICT);
        }

        LocalDateTime now = LocalDateTime.now();
        try
        {
            upsertPhone(userId, countryCode, encrypted, now);
        }
        catch (DuplicateKeyException e)
        {
            // 唯一索引是并发兜底：唯一键冲突只可能来自 phone_hash 被其他账号抢占
            phoneAuthAuditService.record(userId, channel, countryCode, phone,
                    PhoneAuthResult.PHONE_TAKEN, PHONE_TAKEN_MESSAGE, clientIp);
            throw new MiniApiException(FrontAuthErrorCode.PHONE_ALREADY_BOUND,
                    PHONE_TAKEN_MESSAGE, HttpStatus.CONFLICT);
        }

        FrontLoginUser loginUser = FrontSecurityUtils.getLoginUser();
        loginUser.setPhoneBound(true);
        tokenService.refreshToken(loginUser);
        phoneAuthAuditService.record(userId, channel, countryCode, phone,
                PhoneAuthResult.SUCCESS, "手机号绑定成功", clientIp);
        return new WechatPhoneResponse(
                true, phoneCryptoService.mask(countryCode, phone), now.format(RESPONSE_TIME_FORMAT));
    }

    private void upsertPhone(
            long userId,
            String countryCode,
            PhoneEncryptionResult encrypted,
            LocalDateTime now)
    {
        PmUserPhone existing = userPhoneMapper.selectOne(
                new LambdaQueryWrapper<PmUserPhone>().eq(PmUserPhone::getUserId, userId));
        if (existing == null)
        {
            PmUserPhone entity = new PmUserPhone();
            entity.setUserId(userId);
            entity.setCountryCode(countryCode);
            entity.setPhoneCiphertext(encrypted.ciphertext());
            entity.setPhoneHash(encrypted.hash());
            entity.setAuthorizedAt(now);
            entity.setCreatedBy(userId);
            entity.setUpdatedBy(userId);
            entity.setCreatedAt(now);
            entity.setUpdatedAt(now);
            userPhoneMapper.insert(entity);
            return;
        }
        userPhoneMapper.update(null, new LambdaUpdateWrapper<PmUserPhone>()
                .eq(PmUserPhone::getUserId, userId)
                .set(PmUserPhone::getCountryCode, countryCode)
                .set(PmUserPhone::getPhoneCiphertext, encrypted.ciphertext())
                .set(PmUserPhone::getPhoneHash, encrypted.hash())
                .set(PmUserPhone::getAuthorizedAt, now)
                .set(PmUserPhone::getUpdatedBy, userId)
                .set(PmUserPhone::getUpdatedAt, now));
    }

    /** 绑定手机号前校验账号状态：白名单通过后仍不允许禁用账号完成注册。 */
    private void requireActiveUser(long userId, String phone, String clientIp)
    {
        requireActiveUser(userId, phone, PhoneAuthChannel.MANUAL, clientIp);
    }

    private void requireActiveUser(long userId, String phone, PhoneAuthChannel channel, String clientIp)
    {
        PmUser user = userMapper.selectById(userId);
        if (user == null || user.getStatus() == null || user.getStatus() != USER_STATUS_NORMAL)
        {
            phoneAuthAuditService.record(userId, channel, COUNTRY_CODE_CN, phone,
                    PhoneAuthResult.ACCOUNT_DISABLED, "账号已被禁用", clientIp);
            throw new MiniApiException(FrontAuthErrorCode.ACCOUNT_DISABLED, "账号已被禁用", HttpStatus.FORBIDDEN);
        }
    }

    /** 手工手机号规范化：去首尾空白后必须命中大陆 11 位手机号规则。 */
    private String normalizeManualPhone(long userId, ManualPhoneCommand command, String clientIp)
    {
        String raw = command == null || command.phone() == null ? "" : command.phone().trim();
        if (!MAINLAND_PHONE.matcher(raw).matches())
        {
            phoneAuthAuditService.record(userId, PhoneAuthChannel.MANUAL, COUNTRY_CODE_CN, raw,
                    PhoneAuthResult.INVALID_FORMAT, "请输入正确的11位大陆手机号", clientIp);
            throw new MiniApiException(FrontAuthErrorCode.INVALID_ARGUMENT,
                    "请输入正确的11位大陆手机号", HttpStatus.BAD_REQUEST);
        }
        return raw;
    }

    private PmUser findByAppIdAndOpenId(String appId, String openId)
    {
        return userMapper.selectOne(new LambdaQueryWrapper<PmUser>()
                .eq(PmUser::getAppId, appId)
                .eq(PmUser::getOpenid, openId)
                .last("LIMIT 1"));
    }

    /**
     * 新建小程序账号：openid 与 unionid 都落库，unionid 允许为空。
     *
     * <p>并发登录时唯一键 {@code (app_id, openid)} 兜底：重复插入后回查已存在账号。</p>
     */
    private PmUser createUser(String appId, String openid, String unionid)
    {
        PmUser user = new PmUser();
        user.setAppId(appId);
        user.setOpenid(openid);
        user.setUnionid(unionid);
        user.setStatus(USER_STATUS_NORMAL);
        LocalDateTime now = LocalDateTime.now();
        user.setCreatedAt(now);
        user.setUpdatedAt(now);
        try
        {
            userMapper.insert(user);
            return user;
        }
        catch (DuplicateKeyException e)
        {
            PmUser existing = findByAppIdAndOpenId(appId, openid);
            if (existing == null)
            {
                throw e;
            }
            return existing;
        }
    }

    private void updateLastLoginAt(Long userId)
    {
        try
        {
            userMapper.update(null, new LambdaUpdateWrapper<PmUser>()
                    .eq(PmUser::getId, userId)
                    .set(PmUser::getLastLoginAt, LocalDateTime.now())
                    .set(PmUser::getUpdatedAt, LocalDateTime.now()));
        }
        catch (Exception e)
        {
            LOG.warn("更新小程序用户最近登录时间失败, userId={}", userId, e);
        }
    }

    private String normalizeCountryCode(String countryCode)
    {
        if (countryCode == null || !countryCode.matches("\\d{1,8}"))
        {
            throw new MiniApiException(1202, "微信手机号服务返回异常", HttpStatus.BAD_GATEWAY);
        }
        return countryCode;
    }

    private String normalizePhone(String countryCode, WechatPhoneInfo phoneInfo)
    {
        String phone = COUNTRY_CODE_CN.equals(countryCode) ? phoneInfo.purePhoneNumber() : phoneInfo.phoneNumber();
        if (phone == null || !phone.matches("\\+?\\d{5,20}"))
        {
            throw new MiniApiException(1202, "微信手机号服务返回异常", HttpStatus.BAD_GATEWAY);
        }
        return phone;
    }

    private boolean isBlank(String value)
    {
        return value == null || value.isBlank();
    }
}
