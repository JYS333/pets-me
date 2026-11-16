package com.ruoyi.front.service.auth;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.ruoyi.api.wechat.WechatMiniProgramApi;
import com.ruoyi.api.wechat.model.WechatCodeSession;
import com.ruoyi.api.wechat.model.WechatPhoneInfo;
import com.ruoyi.front.domain.command.WechatLoginCommand;
import com.ruoyi.front.domain.command.WechatPhoneCommand;
import com.ruoyi.front.domain.entity.PmUser;
import com.ruoyi.front.domain.entity.PmUserPhone;
import com.ruoyi.front.domain.response.WechatLoginResponse;
import com.ruoyi.front.domain.response.WechatPhoneResponse;
import com.ruoyi.front.exception.MiniApiException;
import com.ruoyi.front.mapper.PmUserMapper;
import com.ruoyi.front.mapper.PmUserPhoneMapper;
import com.ruoyi.front.security.FrontLoginUser;
import com.ruoyi.front.security.FrontSecurityUtils;
import com.ruoyi.front.security.IMiniProgramTokenService;
import com.ruoyi.front.security.MiniProgramToken;
import com.ruoyi.front.security.PhoneCryptoService;
import com.ruoyi.front.security.PhoneEncryptionResult;
import com.ruoyi.pets.service.profile.ProfileService;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

/**
 * 微信小程序登录与手机号授权实现。
 */
@Service
public class WechatAuthServiceImpl implements IWechatAuthService
{
    private static final Logger LOG = LoggerFactory.getLogger(WechatAuthServiceImpl.class);
    private static final int USER_STATUS_NORMAL = 0;
    private static final DateTimeFormatter RESPONSE_TIME_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final WechatMiniProgramApi wechatApi;
    private final PmUserMapper userMapper;
    private final PmUserPhoneMapper userPhoneMapper;
    private final IMiniProgramTokenService tokenService;
    private final PhoneCryptoService phoneCryptoService;
    private final ProfileService profileService;

    public WechatAuthServiceImpl(
            WechatMiniProgramApi wechatApi,
            PmUserMapper userMapper,
            PmUserPhoneMapper userPhoneMapper,
            IMiniProgramTokenService tokenService,
            PhoneCryptoService phoneCryptoService,
            ProfileService profileService)
    {
        this.wechatApi = wechatApi;
        this.userMapper = userMapper;
        this.userPhoneMapper = userPhoneMapper;
        this.tokenService = tokenService;
        this.phoneCryptoService = phoneCryptoService;
        this.profileService = profileService;
    }

    @Override
    public WechatLoginResponse login(WechatLoginCommand command)
    {
        WechatCodeSession session = wechatApi.codeToSession(command.code());
        PmUser user = findByAppIdAndOpenId(session.appId(), session.openid());
        if (user == null)
        {
            user = createUser(session);
        }
        else if (isBlank(user.getUnionid()) && !isBlank(session.unionid()))
        {
            userMapper.update(null, new LambdaUpdateWrapper<PmUser>()
                    .eq(PmUser::getId, user.getId())
                    .isNull(PmUser::getUnionid)
                    .set(PmUser::getUnionid, session.unionid()));
            user.setUnionid(session.unionid());
        }

        if (user.getStatus() == null || user.getStatus() != USER_STATUS_NORMAL)
        {
            throw new MiniApiException(1003, "账号已被禁用", HttpStatus.FORBIDDEN);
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
        return new WechatLoginResponse(token.value(), "Bearer", expiresIn, phoneBound);
    }

    @Override
    public WechatPhoneResponse authorizePhone(long userId, WechatPhoneCommand command)
    {
        WechatPhoneInfo phoneInfo = wechatApi.getPhoneNumber(command.code());
        String countryCode = normalizeCountryCode(phoneInfo.countryCode());
        String phone = normalizePhone(countryCode, phoneInfo);
        PhoneEncryptionResult encrypted = phoneCryptoService.encrypt(countryCode, phone);
        LocalDateTime now = LocalDateTime.now();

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
            entity.setCreatedAt(now);
            entity.setUpdatedAt(now);
            try
            {
                userPhoneMapper.insert(entity);
            }
            catch (DuplicateKeyException e)
            {
                updatePhone(userId, countryCode, encrypted, now);
            }
        }
        else
        {
            updatePhone(userId, countryCode, encrypted, now);
        }

        FrontLoginUser loginUser = FrontSecurityUtils.getLoginUser();
        loginUser.setPhoneBound(true);
        tokenService.refreshToken(loginUser);
        return new WechatPhoneResponse(
                true, phoneCryptoService.mask(countryCode, phone), now.format(RESPONSE_TIME_FORMAT));
    }

    private PmUser findByAppIdAndOpenId(String appId, String openId)
    {
        return userMapper.selectOne(new LambdaQueryWrapper<PmUser>()
                .eq(PmUser::getAppId, appId)
                .eq(PmUser::getOpenid, openId)
                .last("LIMIT 1"));
    }

    private PmUser createUser(WechatCodeSession session)
    {
        PmUser user = new PmUser();
        user.setAppId(session.appId());
        user.setOpenid(session.openid());
        user.setUnionid(session.unionid());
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
            PmUser existing = findByAppIdAndOpenId(session.appId(), session.openid());
            if (existing == null)
            {
                throw e;
            }
            return existing;
        }
    }

    private void updatePhone(
            long userId,
            String countryCode,
            PhoneEncryptionResult encrypted,
            LocalDateTime now)
    {
        userPhoneMapper.update(null, new LambdaUpdateWrapper<PmUserPhone>()
                .eq(PmUserPhone::getUserId, userId)
                .set(PmUserPhone::getCountryCode, countryCode)
                .set(PmUserPhone::getPhoneCiphertext, encrypted.ciphertext())
                .set(PmUserPhone::getPhoneHash, encrypted.hash())
                .set(PmUserPhone::getAuthorizedAt, now)
                .set(PmUserPhone::getUpdatedAt, now));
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
        String phone = "86".equals(countryCode) ? phoneInfo.purePhoneNumber() : phoneInfo.phoneNumber();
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
