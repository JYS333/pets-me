package com.ruoyi.front.service.auth;

import com.ruoyi.front.domain.PhoneAuthChannel;
import com.ruoyi.front.domain.PhoneAuthResult;
import com.ruoyi.front.domain.entity.PmPhoneAuthLog;
import com.ruoyi.front.mapper.PmPhoneAuthLogMapper;
import com.ruoyi.pets.security.PhoneCryptoService;
import java.time.LocalDateTime;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * 手机号认证审计。
 *
 * <p>审计只记录脱敏手机号和 HMAC 索引，任何情况下都不写明文手机号、code 或密文。
 * 审计失败不得影响认证主流程，因此写库异常只告警不抛出。</p>
 */
@Service
public class PhoneAuthAuditService
{
    private static final Logger LOG = LoggerFactory.getLogger(PhoneAuthAuditService.class);
    private static final Pattern MAINLAND_PHONE = Pattern.compile("^1[3-9]\\d{9}$");
    private static final Pattern NON_DIGIT = Pattern.compile("\\D");
    private static final String DEFAULT_COUNTRY_CODE = "86";
    private static final int REASON_MAX_LENGTH = 255;

    private final PmPhoneAuthLogMapper auditLogMapper;
    private final PhoneCryptoService phoneCryptoService;

    public PhoneAuthAuditService(PmPhoneAuthLogMapper auditLogMapper, PhoneCryptoService phoneCryptoService)
    {
        this.auditLogMapper = auditLogMapper;
        this.phoneCryptoService = phoneCryptoService;
    }

    /**
     * 记录一次手机号认证尝试。
     *
     * @param userId 已认证用户 ID，可空
     * @param channel 认证渠道
     * @param countryCode 国家码，空值时按 86 处理
     * @param rawPhone 请求手机号原文，仅在本方法内转换为脱敏值与 HMAC 索引
     * @param result 认证结果
     * @param reason 可直接展示或运维排查的原因
     * @param clientIp 请求来源 IP
     */
    public void record(
            Long userId,
            PhoneAuthChannel channel,
            String countryCode,
            String rawPhone,
            PhoneAuthResult result,
            String reason,
            String clientIp)
    {
        String normalizedCountryCode =
                countryCode == null || countryCode.isBlank() ? DEFAULT_COUNTRY_CODE : countryCode;
        String digits = toDigits(rawPhone);
        PmPhoneAuthLog entity = new PmPhoneAuthLog();
        entity.setUserId(userId);
        entity.setChannel(channel.value());
        entity.setCountryCode(normalizedCountryCode);
        entity.setPhoneMasked(maskForAudit(digits));
        entity.setPhoneHash(MAINLAND_PHONE.matcher(digits).matches()
                ? phoneCryptoService.hash(normalizedCountryCode, digits)
                : null);
        entity.setResult(result.value());
        entity.setReason(truncate(reason));
        entity.setClientIp(clientIp == null ? "" : truncate(clientIp));
        entity.setCreatedBy(userId);
        entity.setUpdatedBy(userId);
        LocalDateTime now = LocalDateTime.now();
        entity.setCreatedAt(now);
        entity.setUpdatedAt(now);
        try
        {
            auditLogMapper.insert(entity);
        }
        catch (RuntimeException e)
        {
            LOG.warn("手机号认证审计写入失败: channel={}, result={}, userId={}",
                    channel.value(), result.value(), userId, e);
        }
    }

    private String toDigits(String rawPhone)
    {
        if (rawPhone == null)
        {
            return "";
        }
        return NON_DIGIT.matcher(rawPhone).replaceAll("");
    }

    /** 非法或残缺手机号也要记录，但不能还原出完整号码。 */
    private String maskForAudit(String digits)
    {
        if (digits.isEmpty())
        {
            return "";
        }
        if (digits.length() >= 11)
        {
            return digits.substring(0, 3) + "****" + digits.substring(7);
        }
        if (digits.length() >= 7)
        {
            return digits.substring(0, 3) + "****";
        }
        return "****";
    }

    private String truncate(String value)
    {
        if (value == null)
        {
            return "";
        }
        return value.length() <= REASON_MAX_LENGTH ? value : value.substring(0, REASON_MAX_LENGTH);
    }
}
