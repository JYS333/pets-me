package com.ruoyi.pets.service.auth;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.ruoyi.pets.domain.entity.PmPhoneWhitelist;
import com.ruoyi.pets.mapper.PmPhoneWhitelistMapper;
import com.ruoyi.pets.security.PhoneCryptoService;
import com.ruoyi.pets.security.PhoneEncryptionResult;
import java.time.LocalDateTime;
import java.util.List;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 白名单手机号维护与判定。
 *
 * <p>小程序手工认证与管理端维护共用本服务：管理端负责增删改，小程序只做 {@link #isAllowed} 判定。
 * 手机号以 AES-GCM 密文 + HMAC 索引落库，列表只返回脱敏值；明文既不返回也不进日志。</p>
 */
@Service
public class PhoneWhitelistService
{
    private static final Logger LOG = LoggerFactory.getLogger(PhoneWhitelistService.class);
    private static final Pattern MAINLAND_PHONE = Pattern.compile("^1[3-9]\\d{9}$");
    private static final String DEFAULT_COUNTRY_CODE = "86";
    private static final int REMARK_MAX_LENGTH = 255;

    private final PmPhoneWhitelistMapper whitelistMapper;
    private final PhoneCryptoService phoneCryptoService;

    public PhoneWhitelistService(PmPhoneWhitelistMapper whitelistMapper, PhoneCryptoService phoneCryptoService)
    {
        this.whitelistMapper = whitelistMapper;
        this.phoneCryptoService = phoneCryptoService;
    }

    /**
     * 判定手机号是否允许手工认证：启用的、未过期的、命中白名单的号码才通过。
     *
     * @param phone 已规范化的手机号（当前仅支持大陆 11 位）
     * @return 是否在白名单内
     */
    public boolean isAllowed(String phone)
    {
        return isAllowed(DEFAULT_COUNTRY_CODE, phone);
    }

    /**
     * 判定手机号是否允许手工认证。
     *
     * @param countryCode 国家码
     * @param phone 已规范化的手机号
     * @return 是否在白名单内
     */
    public boolean isAllowed(String countryCode, String phone)
    {
        if (phone == null || phone.isBlank())
        {
            return false;
        }
        String normalizedCountryCode =
                countryCode == null || countryCode.isBlank() ? DEFAULT_COUNTRY_CODE : countryCode;
        String hash = phoneCryptoService.hash(normalizedCountryCode, phone);
        PmPhoneWhitelist matched = whitelistMapper.selectOne(new LambdaQueryWrapper<PmPhoneWhitelist>()
                .eq(PmPhoneWhitelist::getPhoneHash, hash)
                .last("LIMIT 1"));
        if (matched == null || !Boolean.TRUE.equals(matched.getEnabled()))
        {
            return false;
        }
        LocalDateTime expiresAt = matched.getExpiresAt();
        return expiresAt == null || expiresAt.isAfter(LocalDateTime.now());
    }

    /** 全量列表，按创建时间倒序，供管理端展示（脱敏）。 */
    public List<PmPhoneWhitelist> listAll()
    {
        return whitelistMapper.selectList(new LambdaQueryWrapper<PmPhoneWhitelist>()
                .orderByDesc(PmPhoneWhitelist::getCreatedAt)
                .orderByDesc(PmPhoneWhitelist::getId));
    }

    public PmPhoneWhitelist getById(long id)
    {
        return whitelistMapper.selectById(id);
    }

    /**
     * 新增白名单号码。
     *
     * @param phone 大陆 11 位手机号
     * @param remark 备注
     * @param expiresAt 过期时间，空表示长期有效
     * @param operatorId 管理端操作人
     * @return 新增后的记录（脱敏）
     */
    @Transactional
    public PmPhoneWhitelist add(String phone, String remark, LocalDateTime expiresAt, Long operatorId)
    {
        String normalized = normalizePhone(phone);
        PhoneEncryptionResult encrypted = phoneCryptoService.encrypt(DEFAULT_COUNTRY_CODE, normalized);
        PmPhoneWhitelist existing = whitelistMapper.selectOne(new LambdaQueryWrapper<PmPhoneWhitelist>()
                .eq(PmPhoneWhitelist::getPhoneHash, encrypted.hash())
                .last("LIMIT 1"));
        if (existing != null)
        {
            throw new IllegalArgumentException("该手机号已在白名单中（ID " + existing.getId() + "）");
        }
        LocalDateTime now = LocalDateTime.now();
        PmPhoneWhitelist entity = new PmPhoneWhitelist();
        entity.setCountryCode(DEFAULT_COUNTRY_CODE);
        entity.setPhoneCiphertext(encrypted.ciphertext());
        entity.setPhoneHash(encrypted.hash());
        entity.setPhoneMasked(phoneCryptoService.mask(DEFAULT_COUNTRY_CODE, normalized));
        entity.setRemark(truncateRemark(remark));
        entity.setEnabled(true);
        entity.setExpiresAt(expiresAt);
        entity.setCreatedBy(operatorId);
        entity.setUpdatedBy(operatorId);
        entity.setCreatedAt(now);
        entity.setUpdatedAt(now);
        try
        {
            whitelistMapper.insert(entity);
        }
        catch (DuplicateKeyException e)
        {
            throw new IllegalArgumentException("该手机号已在白名单中");
        }
        LOG.info("新增白名单手机号: id={}, masked={}, operatorId={}", entity.getId(), entity.getPhoneMasked(), operatorId);
        return entity;
    }

    /**
     * 更新白名单记录。手机号本身不支持修改，需要换号时先删后加。
     *
     * @param id 记录 ID
     * @param remark 备注，null 表示不改
     * @param enabled 是否启用，null 表示不改
     * @param expiresAt 过期时间，null 表示改为长期有效
     * @param operatorId 管理端操作人
     * @return 更新后的记录
     */
    @Transactional
    public PmPhoneWhitelist update(long id, String remark, Boolean enabled, LocalDateTime expiresAt, Long operatorId)
    {
        PmPhoneWhitelist entity = whitelistMapper.selectById(id);
        if (entity == null)
        {
            throw new IllegalArgumentException("白名单记录不存在");
        }
        if (remark != null)
        {
            entity.setRemark(truncateRemark(remark));
        }
        if (enabled != null)
        {
            entity.setEnabled(enabled);
        }
        entity.setExpiresAt(expiresAt);
        entity.setUpdatedBy(operatorId);
        entity.setUpdatedAt(LocalDateTime.now());
        whitelistMapper.updateById(entity);
        LOG.info("更新白名单手机号: id={}, enabled={}, operatorId={}", id, entity.getEnabled(), operatorId);
        return entity;
    }

    /** 物理删除，与项目其他业务表的删除策略一致。 */
    @Transactional
    public void remove(long id)
    {
        whitelistMapper.deleteById(id);
        LOG.info("删除白名单手机号: id={}", id);
    }

    private String normalizePhone(String phone)
    {
        String value = phone == null ? "" : phone.trim();
        if (!MAINLAND_PHONE.matcher(value).matches())
        {
            throw new IllegalArgumentException("请输入正确的11位大陆手机号");
        }
        return value;
    }

    private String truncateRemark(String remark)
    {
        if (remark == null)
        {
            return "";
        }
        String value = remark.trim();
        return value.length() <= REMARK_MAX_LENGTH ? value : value.substring(0, REMARK_MAX_LENGTH);
    }
}
