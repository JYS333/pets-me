package com.ruoyi.pets.service.profile;

import com.ruoyi.pets.domain.PetsErrorCode;
import com.ruoyi.pets.domain.entity.PmUserStatusLog;
import com.ruoyi.pets.domain.query.RegisteredUserRow;
import com.ruoyi.pets.domain.result.CommunityResponses.PageResult;
import com.ruoyi.pets.domain.result.RegisteredUserView;
import com.ruoyi.pets.domain.result.UserStatusLogView;
import com.ruoyi.pets.exception.PetsBusinessException;
import com.ruoyi.pets.mapper.PmUserStatusLogMapper;
import com.ruoyi.pets.mapper.RegisteredUserQueryMapper;
import com.ruoyi.pets.security.PhoneCryptoService;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 管理端小程序用户查询与账号状态管理。
 *
 * <p>用于「宠物社区 → 注册用户」页面：把认证域账号（`pm_user`）、社区资料（`pm_user_profile`）
 * 和手机号（`pm_user_phone`）聚合成一屏可查的读模型。手机号在服务层解密后立即脱敏，
 * 任何位置都不输出密文或明文。</p>
 */
@Service
public class RegisteredUserService
{
    private static final Logger LOG = LoggerFactory.getLogger(RegisteredUserService.class);
    private static final Pattern MAINLAND_PHONE = Pattern.compile("^1[3-9]\\d{9}$");
    private static final String COUNTRY_CODE_CN = "86";
    private static final String STATUS_REGISTERED = "registered";
    private static final String STATUS_UNREGISTERED = "unregistered";
    private static final String ACCOUNT_ACTIVE = "active";
    private static final String ACCOUNT_DISABLED = "disabled";
    private static final int MAX_PAGE_SIZE = 100;
    private static final int USER_STATUS_NORMAL = 0;
    private static final int USER_STATUS_DISABLED = 1;
    private static final int MAX_STATUS_REASON_LENGTH = 200;

    private final RegisteredUserQueryMapper queryMapper;
    private final PmUserStatusLogMapper statusLogMapper;
    private final PhoneCryptoService phoneCryptoService;

    public RegisteredUserService(
            RegisteredUserQueryMapper queryMapper,
            PmUserStatusLogMapper statusLogMapper,
            PhoneCryptoService phoneCryptoService)
    {
        this.queryMapper = queryMapper;
        this.statusLogMapper = statusLogMapper;
        this.phoneCryptoService = phoneCryptoService;
    }

    /**
     * 分页查询注册用户。
     *
     * @param keyword 昵称/公开用户号关键字；输入完整 11 位手机号时按手机号精确匹配
     * @param cityKeyword 城市关键字
     * @param registered `registered`/`unregistered`，空表示全部
     * @param accountStatus `active`/`disabled`，空表示全部
     * @param page 页码，从 1 开始
     * @param pageSize 每页条数，上限 100
     */
    public PageResult<RegisteredUserView> page(
            String keyword,
            String cityKeyword,
            String registered,
            String accountStatus,
            int page,
            int pageSize)
    {
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(pageSize, 1), MAX_PAGE_SIZE);
        String normalizedKeyword = trimToEmpty(keyword);
        String phoneHash = toPhoneHash(normalizedKeyword);
        // 手机号是精确匹配：换算成 HMAC 后不再参与昵称模糊匹配，避免把号码当昵称搜索
        String fuzzyKeyword = phoneHash == null ? normalizedKeyword : "";
        String normalizedCity = trimToEmpty(cityKeyword);
        String normalizedRegistered = normalizeEnum(registered, STATUS_REGISTERED, STATUS_UNREGISTERED);
        String normalizedAccountStatus = normalizeEnum(accountStatus, ACCOUNT_ACTIVE, ACCOUNT_DISABLED);

        List<RegisteredUserView> items = queryMapper
                .selectRegisteredUsers(fuzzyKeyword, phoneHash, normalizedCity, normalizedRegistered,
                        normalizedAccountStatus, (safePage - 1) * safeSize, safeSize)
                .stream()
                .map(this::toView)
                .toList();
        long total = queryMapper.countRegisteredUsers(
                fuzzyKeyword, phoneHash, normalizedCity, normalizedRegistered, normalizedAccountStatus);
        return PageResult.of(items, safePage, safeSize, total);
    }

    /** 单条详情，用户不存在时返回 USER_NOT_FOUND。 */
    public RegisteredUserView detail(long userId)
    {
        RegisteredUserRow row = queryMapper.selectRegisteredUser(userId);
        if (row == null)
        {
            throw new PetsBusinessException(PetsErrorCode.USER_NOT_FOUND, "用户不存在");
        }
        return toView(row);
    }

    /**
     * 封禁或解封小程序用户。
     *
     * <p>状态更新与审计日志同一事务提交。状态未变化时不写假日志，直接返回业务错误。</p>
     *
     * @param userId 目标小程序用户 ID
     * @param targetStatus `active` 或 `disabled`
     * @param reason 高风险操作原因，去首尾空格后 1-200 字
     * @param operatorId 管理端 sys_user.user_id
     * @param operatorName 管理端登录名
     */
    @Transactional
    public RegisteredUserView updateStatus(
            long userId,
            String targetStatus,
            String reason,
            long operatorId,
            String operatorName)
    {
        String normalizedStatus = normalizeRequiredStatus(targetStatus);
        String normalizedReason = normalizeStatusReason(reason);
        Integer currentValue = queryMapper.selectUserStatusForUpdate(userId);
        if (currentValue == null)
        {
            throw new PetsBusinessException(PetsErrorCode.USER_NOT_FOUND, "用户不存在");
        }
        String currentStatus = currentValue == USER_STATUS_NORMAL ? ACCOUNT_ACTIVE : ACCOUNT_DISABLED;
        if (currentStatus.equals(normalizedStatus))
        {
            throw new PetsBusinessException(PetsErrorCode.INVALID_ARGUMENT, "账号状态未变化");
        }

        int targetValue = ACCOUNT_ACTIVE.equals(normalizedStatus) ? USER_STATUS_NORMAL : USER_STATUS_DISABLED;
        if (queryMapper.updateUserStatus(userId, targetValue, operatorId) != 1)
        {
            throw new PetsBusinessException(PetsErrorCode.USER_NOT_FOUND, "用户不存在");
        }

        PmUserStatusLog log = new PmUserStatusLog();
        log.setUserId(userId);
        log.setBeforeStatus(currentStatus);
        log.setAfterStatus(normalizedStatus);
        log.setReason(normalizedReason);
        log.setOperatorId(operatorId);
        log.setOperatorName(nullToEmpty(operatorName));
        log.setCreatedBy(operatorId);
        log.setUpdatedBy(operatorId);
        statusLogMapper.insert(log);
        return detail(userId);
    }

    /** 分页查询用户状态操作历史，最新操作在前。 */
    public PageResult<UserStatusLogView> statusLogs(long userId, int page, int pageSize)
    {
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(pageSize, 1), MAX_PAGE_SIZE);
        List<UserStatusLogView> items = statusLogMapper.selectList(
                        new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<PmUserStatusLog>()
                                .eq(PmUserStatusLog::getUserId, userId)
                                .orderByDesc(PmUserStatusLog::getCreatedAt, PmUserStatusLog::getId)
                                .last("LIMIT " + safeSize + " OFFSET " + (safePage - 1) * safeSize))
                .stream()
                .map(this::toStatusLogView)
                .toList();
        long total = statusLogMapper.selectCount(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<PmUserStatusLog>()
                        .eq(PmUserStatusLog::getUserId, userId));
        return PageResult.of(items, safePage, safeSize, total);
    }

    private RegisteredUserView toView(RegisteredUserRow row)
    {
        String phoneMasked = maskedPhone(row);
        boolean phoneBound = row.getPhoneCiphertext() != null;
        boolean registered = row.getRegisteredAt() != null || phoneBound;
        return new RegisteredUserView(
                Long.toString(row.getUserId()),
                nullToEmpty(row.getPublicUserNo()),
                nullToEmpty(row.getNickname()),
                nullToEmpty(row.getAvatarUrl()),
                nullToEmpty(row.getBio()),
                row.getGender() == null ? 0 : row.getGender(),
                Boolean.TRUE.equals(row.getIsGenderVisible()),
                dateOrEmpty(row.getBirthday()),
                nullToEmpty(row.getCity()),
                phoneMasked,
                phoneBound,
                registered ? STATUS_REGISTERED : STATUS_UNREGISTERED,
                row.getUserStatus() != null && row.getUserStatus() == 0 ? ACCOUNT_ACTIVE : ACCOUNT_DISABLED,
                timeOrEmpty(row.getRegisteredAt()),
                timeOrEmpty(row.getUserCreatedAt()),
                timeOrEmpty(row.getLastLoginAt()),
                intToLong(row.getPostCount()),
                intToLong(row.getLikeCount()),
                intToLong(row.getCreatedVoteCount()),
                intToLong(row.getPetCount()),
                intToLong(row.getFollowerCount()),
                intToLong(row.getFollowingCount()),
                nullToEmpty(row.getAppId()),
                nullToEmpty(row.getOpenid()),
                nullToEmpty(row.getUnionid()));
    }

    private String maskedPhone(RegisteredUserRow row)
    {
        if (row.getPhoneCiphertext() == null || row.getPhoneCiphertext().isBlank())
        {
            return "";
        }
        try
        {
            String plain = phoneCryptoService.decrypt(row.getPhoneCiphertext());
            String countryCode = row.getPhoneCountryCode() == null || row.getPhoneCountryCode().isBlank()
                    ? COUNTRY_CODE_CN
                    : row.getPhoneCountryCode();
            return phoneCryptoService.mask(countryCode, plain);
        }
        catch (RuntimeException e)
        {
            // 密钥轮换或历史脏数据不应让整页查询失败，只降级为不展示号码
            LOG.warn("注册用户手机号脱敏失败, userId={}", row.getUserId(), e);
            return "";
        }
    }

    private String toPhoneHash(String keyword)
    {
        if (keyword == null || !MAINLAND_PHONE.matcher(keyword).matches())
        {
            return null;
        }
        return phoneCryptoService.hash(COUNTRY_CODE_CN, keyword);
    }

    private String normalizeEnum(String value, String first, String second)
    {
        String normalized = trimToEmpty(value).toLowerCase();
        return first.equals(normalized) || second.equals(normalized) ? normalized : "";
    }

    private String normalizeRequiredStatus(String value)
    {
        String normalized = trimToEmpty(value).toLowerCase();
        if (!ACCOUNT_ACTIVE.equals(normalized) && !ACCOUNT_DISABLED.equals(normalized))
        {
            throw new PetsBusinessException(PetsErrorCode.INVALID_ARGUMENT, "账号状态必须为 active 或 disabled");
        }
        return normalized;
    }

    private String normalizeStatusReason(String value)
    {
        String normalized = trimToEmpty(value);
        if (normalized.isEmpty())
        {
            throw new PetsBusinessException(PetsErrorCode.INVALID_ARGUMENT, "封禁或解封原因不能为空");
        }
        if (normalized.length() > MAX_STATUS_REASON_LENGTH)
        {
            throw new PetsBusinessException(PetsErrorCode.INVALID_ARGUMENT,
                    "封禁或解封原因不能超过" + MAX_STATUS_REASON_LENGTH + "字");
        }
        return normalized;
    }

    private UserStatusLogView toStatusLogView(PmUserStatusLog log)
    {
        return new UserStatusLogView(
                log.getId() == null ? "" : log.getId().toString(),
                log.getUserId() == null ? "" : log.getUserId().toString(),
                nullToEmpty(log.getBeforeStatus()),
                nullToEmpty(log.getAfterStatus()),
                nullToEmpty(log.getReason()),
                log.getOperatorId() == null ? "" : log.getOperatorId().toString(),
                nullToEmpty(log.getOperatorName()),
                timeOrEmpty(log.getCreatedAt()));
    }

    private String trimToEmpty(String value)
    {
        return value == null ? "" : value.trim();
    }

    private String nullToEmpty(String value)
    {
        return value == null ? "" : value;
    }

    private String dateOrEmpty(LocalDate value)
    {
        return value == null ? "" : value.toString();
    }

    private String timeOrEmpty(LocalDateTime value)
    {
        return value == null ? "" : value.toString();
    }

    private long intToLong(Integer value)
    {
        return value == null ? 0L : value.longValue();
    }
}
