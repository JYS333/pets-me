package com.ruoyi.front.service.auth;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.ruoyi.front.domain.entity.PmUser;
import com.ruoyi.front.domain.entity.PmUserPhone;
import com.ruoyi.front.mapper.PmUserMapper;
import com.ruoyi.front.mapper.PmUserPhoneMapper;
import com.ruoyi.pets.security.PhoneCryptoService;
import com.ruoyi.pets.service.profile.UserAccountPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * 认证域账号信息适配：把 `pm_user` / `pm_user_phone` 转换为社区资料需要的账号状态。
 *
 * <p>手机号在库里只有 AES-GCM 密文，这里解密后再脱敏，任何对外响应都不含明文手机号。</p>
 */
@Component
public class FrontUserAccountAdapter implements UserAccountPort
{
    private static final Logger LOG = LoggerFactory.getLogger(FrontUserAccountAdapter.class);
    private static final int USER_STATUS_NORMAL = 0;
    private static final String ACCOUNT_ACTIVE = "active";
    private static final String ACCOUNT_DISABLED = "disabled";

    private final PmUserMapper userMapper;
    private final PmUserPhoneMapper userPhoneMapper;
    private final PhoneCryptoService phoneCryptoService;

    public FrontUserAccountAdapter(
            PmUserMapper userMapper,
            PmUserPhoneMapper userPhoneMapper,
            PhoneCryptoService phoneCryptoService)
    {
        this.userMapper = userMapper;
        this.userPhoneMapper = userPhoneMapper;
        this.phoneCryptoService = phoneCryptoService;
    }

    @Override
    public AccountInfo describe(long userId)
    {
        PmUser user = userMapper.selectById(userId);
        String accountStatus = user == null || user.getStatus() == null || user.getStatus() != USER_STATUS_NORMAL
                ? ACCOUNT_DISABLED
                : ACCOUNT_ACTIVE;
        PmUserPhone phone = userPhoneMapper.selectOne(new LambdaQueryWrapper<PmUserPhone>()
                .eq(PmUserPhone::getUserId, userId)
                .last("LIMIT 1"));
        if (phone == null)
        {
            return new AccountInfo(false, "", accountStatus);
        }
        return new AccountInfo(true, maskedPhone(phone), accountStatus);
    }

    private String maskedPhone(PmUserPhone phone)
    {
        try
        {
            String plain = phoneCryptoService.decrypt(phone.getPhoneCiphertext());
            return phoneCryptoService.mask(phone.getCountryCode(), plain);
        }
        catch (RuntimeException e)
        {
            // 密钥轮换或历史脏数据不应让资料读取失败，只降级为不返回脱敏号
            LOG.warn("脱敏手机号失败, userId={}", phone.getUserId(), e);
            return "";
        }
    }
}
