package com.ruoyi.pets.service.policy;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.ruoyi.pets.domain.PetsErrorCode;
import com.ruoyi.pets.domain.command.PolicyCommand;
import com.ruoyi.pets.domain.entity.PmPolicy;
import com.ruoyi.pets.domain.result.CommunityResponses.PageResult;
import com.ruoyi.pets.domain.result.PolicyResponses.AdminPolicy;
import com.ruoyi.pets.domain.result.PolicyResponses.PolicyDetail;
import com.ruoyi.pets.domain.result.PolicyResponses.PolicySummary;
import com.ruoyi.pets.exception.PetsBusinessException;
import com.ruoyi.pets.mapper.PmPolicyMapper;
import com.ruoyi.pets.support.HtmlSanitizer;
import com.ruoyi.pets.support.TimeSupport;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 协议与规范：小程序匿名读取入口与详情，管理端维护正文（契约 §5.41）。
 *
 * <p>`keyword` 是稳定标识：设置页入口、登录确认浮层和外部深链都按它寻址，创建后不可修改。
 * 正文入库前统一走 {@link HtmlSanitizer} 白名单过滤，下发前再过滤一次，避免存量脏数据带着脚本出去。</p>
 */
@Service
public class PolicyService
{
    /** 与数据库 CHECK 约束保持一致。 */
    private static final Pattern KEYWORD_PATTERN = Pattern.compile("^[a-z0-9][a-z0-9-]{0,63}$");
    /** 首期固定协议：必须保持启用且不可删除。 */
    public static final String KEYWORD_PRIVACY = "privacy";
    private static final int TITLE_MAX_LENGTH = 100;
    private static final int REMARK_MAX_LENGTH = 255;
    private static final int CONTENT_MAX_LENGTH = 200_000;
    private static final int MAX_PAGE_SIZE = 100;

    private final PmPolicyMapper policyMapper;

    public PolicyService(PmPolicyMapper policyMapper)
    {
        this.policyMapper = policyMapper;
    }

    // ------------------------------------------------------------------ 小程序读

    /**
     * 小程序协议列表：只返回已启用协议。
     *
     * @return 按 sortOrder、keyword 升序的入口列表
     */
    public List<PolicySummary> listPublic()
    {
        return policyMapper.selectList(new LambdaQueryWrapper<PmPolicy>()
                        .eq(PmPolicy::getEnabled, true)
                        .orderByAsc(PmPolicy::getSortOrder)
                        .orderByAsc(PmPolicy::getKeyword))
                .stream()
                .map(policy -> new PolicySummary(
                        policy.getKeyword(),
                        policy.getTitle(),
                        policy.getSortOrder() == null ? 0 : policy.getSortOrder(),
                        TimeSupport.toOffsetDateTime(policy.getUpdatedAt())))
                .toList();
    }

    /**
     * 小程序协议详情。
     *
     * @param keyword 稳定协议关键字，大小写不敏感
     * @return 协议详情；未找到或已停用一律按不存在处理
     */
    public PolicyDetail getPublic(String keyword)
    {
        String normalized = normalizeKeywordOrNull(keyword);
        if (normalized == null)
        {
            throw new PetsBusinessException(PetsErrorCode.POLICY_NOT_FOUND, "协议暂未收录");
        }
        PmPolicy policy = findByKeyword(normalized);
        if (policy == null || !Boolean.TRUE.equals(policy.getEnabled()))
        {
            throw new PetsBusinessException(PetsErrorCode.POLICY_NOT_FOUND, "协议暂未收录");
        }
        return new PolicyDetail(
                policy.getKeyword(),
                policy.getTitle(),
                HtmlSanitizer.clean(policy.getContent()),
                TimeSupport.toOffsetDateTime(policy.getUpdatedAt()));
    }

    // ------------------------------------------------------------------ 管理端

    public PageResult<AdminPolicy> list(String keyword, String title, Boolean enabled, int page, int pageSize)
    {
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(pageSize, 1), MAX_PAGE_SIZE);
        LambdaQueryWrapper<PmPolicy> query = new LambdaQueryWrapper<>();
        if (keyword != null && !keyword.isBlank())
        {
            query.like(PmPolicy::getKeyword, keyword.trim().toLowerCase(Locale.ROOT));
        }
        if (title != null && !title.isBlank())
        {
            query.like(PmPolicy::getTitle, title.trim());
        }
        if (enabled != null)
        {
            query.eq(PmPolicy::getEnabled, enabled);
        }
        query.orderByAsc(PmPolicy::getSortOrder).orderByAsc(PmPolicy::getKeyword);
        long total = policyMapper.selectCount(query);
        List<AdminPolicy> items = policyMapper.selectList(query
                        .last("LIMIT " + safeSize + " OFFSET " + (safePage - 1) * safeSize))
                .stream()
                .map(this::toAdminView)
                .toList();
        return PageResult.of(items, safePage, safeSize, total);
    }

    /**
     * 管理端单条详情：包含停用项，供编辑页回填。
     *
     * @param keyword 稳定协议关键字
     * @return 配置行
     */
    public AdminPolicy getAdmin(String keyword)
    {
        String normalized = normalizeKeywordOrNull(keyword);
        if (normalized == null)
        {
            throw new PetsBusinessException(PetsErrorCode.POLICY_NOT_FOUND, "协议不存在");
        }
        PmPolicy policy = findByKeyword(normalized);
        if (policy == null)
        {
            throw new PetsBusinessException(PetsErrorCode.POLICY_NOT_FOUND, "协议不存在");
        }
        return toAdminView(policy);
    }

    /** 当前全部关键字，供管理端提示「哪些入口已被占用」。 */
    public List<String> keywords()
    {
        return policyMapper.selectList(new LambdaQueryWrapper<PmPolicy>()
                        .orderByAsc(PmPolicy::getSortOrder)
                        .orderByAsc(PmPolicy::getKeyword))
                .stream()
                .map(PmPolicy::getKeyword)
                .toList();
    }

    @Transactional
    public AdminPolicy create(PolicyCommand command, Long operatorId)
    {
        if (command == null)
        {
            throw new PetsBusinessException(PetsErrorCode.INVALID_ARGUMENT, "协议内容不能为空");
        }
        String keyword = requireKeyword(command.keyword());
        if (findByKeyword(keyword) != null)
        {
            throw new PetsBusinessException(PetsErrorCode.INVALID_ARGUMENT, "协议关键字已存在");
        }
        PmPolicy policy = new PmPolicy();
        policy.setKeyword(keyword);
        applyContent(policy, command, true);
        LocalDateTime now = LocalDateTime.now();
        policy.setCreatedBy(operatorId);
        policy.setUpdatedBy(operatorId);
        policy.setCreatedAt(now);
        policy.setUpdatedAt(now);
        try
        {
            policyMapper.insert(policy);
        }
        catch (DuplicateKeyException exception)
        {
            throw new PetsBusinessException(PetsErrorCode.INVALID_ARGUMENT, "协议关键字已存在");
        }
        return toAdminView(policy);
    }

    /**
     * 编辑协议：关键字不可修改；`privacy` 必须保持启用。
     *
     * @param keyword 路径上的稳定关键字
     * @param command 管理端请求（keyword 字段被忽略）
     * @param operatorId 管理端操作人
     * @return 更新后的配置行
     */
    @Transactional
    public AdminPolicy update(String keyword, PolicyCommand command, Long operatorId)
    {
        if (command == null)
        {
            throw new PetsBusinessException(PetsErrorCode.INVALID_ARGUMENT, "协议内容不能为空");
        }
        String normalized = normalizeKeywordOrNull(keyword);
        PmPolicy policy = normalized == null ? null : findByKeyword(normalized);
        if (policy == null)
        {
            throw new PetsBusinessException(PetsErrorCode.POLICY_NOT_FOUND, "协议不存在");
        }
        if (command.keyword() != null && !command.keyword().isBlank()
                && !normalized.equals(normalizeKeywordOrNull(command.keyword())))
        {
            throw new PetsBusinessException(PetsErrorCode.INVALID_ARGUMENT, "协议关键字不可修改");
        }
        applyContent(policy, command, false);
        if (KEYWORD_PRIVACY.equals(policy.getKeyword()) && !Boolean.TRUE.equals(policy.getEnabled()))
        {
            throw new PetsBusinessException(PetsErrorCode.INVALID_ARGUMENT,
                    "用户隐私协议必须保持启用");
        }
        policy.setUpdatedBy(operatorId);
        policy.setUpdatedAt(LocalDateTime.now());
        policyMapper.updateById(policy);
        return toAdminView(policy);
    }

    @Transactional
    public void remove(String keyword)
    {
        String normalized = normalizeKeywordOrNull(keyword);
        PmPolicy policy = normalized == null ? null : findByKeyword(normalized);
        if (policy == null)
        {
            throw new PetsBusinessException(PetsErrorCode.POLICY_NOT_FOUND, "协议不存在");
        }
        if (KEYWORD_PRIVACY.equals(policy.getKeyword()))
        {
            throw new PetsBusinessException(PetsErrorCode.INVALID_ARGUMENT,
                    "用户隐私协议不允许删除，可修改正文或停用以外的字段");
        }
        policyMapper.deleteById(policy.getId());
    }

    // ------------------------------------------------------------------ 内部

    private void applyContent(PmPolicy policy, PolicyCommand command, boolean isCreate)
    {
        String title = command.title() == null ? "" : command.title().trim();
        if (title.isEmpty())
        {
            throw new PetsBusinessException(PetsErrorCode.INVALID_ARGUMENT, "协议标题不能为空");
        }
        if (title.length() > TITLE_MAX_LENGTH)
        {
            throw new PetsBusinessException(PetsErrorCode.INVALID_ARGUMENT,
                    "协议标题不能超过 " + TITLE_MAX_LENGTH + " 个字符");
        }
        String rawContent = command.content() == null ? "" : command.content();
        if (rawContent.length() > CONTENT_MAX_LENGTH)
        {
            throw new PetsBusinessException(PetsErrorCode.INVALID_ARGUMENT,
                    "协议正文不能超过 " + CONTENT_MAX_LENGTH + " 个字符");
        }
        if (!HtmlSanitizer.hasContent(rawContent))
        {
            throw new PetsBusinessException(PetsErrorCode.INVALID_ARGUMENT, "协议正文不能为空");
        }
        boolean enabled = command.enabled() == null ? (isCreate || Boolean.TRUE.equals(policy.getEnabled()))
                : command.enabled();
        policy.setTitle(title);
        policy.setContent(HtmlSanitizer.clean(rawContent));
        policy.setEnabled(enabled);
        if (command.sortOrder() != null)
        {
            policy.setSortOrder(command.sortOrder());
        }
        else if (isCreate)
        {
            policy.setSortOrder(0);
        }
        if (command.remark() != null)
        {
            String remark = command.remark().trim();
            policy.setRemark(remark.length() > REMARK_MAX_LENGTH
                    ? remark.substring(0, REMARK_MAX_LENGTH)
                    : remark);
        }
        else if (isCreate)
        {
            policy.setRemark("");
        }
    }

    private PmPolicy findByKeyword(String keyword)
    {
        return policyMapper.selectOne(new LambdaQueryWrapper<PmPolicy>()
                .eq(PmPolicy::getKeyword, keyword)
                .last("LIMIT 1"));
    }

    private String requireKeyword(String value)
    {
        String normalized = normalizeKeywordOrNull(value);
        if (normalized == null)
        {
            throw new PetsBusinessException(PetsErrorCode.INVALID_ARGUMENT,
                    "协议关键字只能是小写字母、数字或短横线，1-64 个字符");
        }
        return normalized;
    }

    private String normalizeKeywordOrNull(String value)
    {
        String normalized = value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
        if (!KEYWORD_PATTERN.matcher(normalized).matches())
        {
            return null;
        }
        return normalized;
    }

    private AdminPolicy toAdminView(PmPolicy policy)
    {
        return new AdminPolicy(
                policy.getId() == null ? "" : Long.toString(policy.getId()),
                policy.getKeyword(),
                policy.getTitle() == null ? "" : policy.getTitle(),
                policy.getContent() == null ? "" : policy.getContent(),
                Boolean.TRUE.equals(policy.getEnabled()),
                policy.getSortOrder() == null ? 0 : policy.getSortOrder(),
                policy.getRemark() == null ? "" : Objects.toString(policy.getRemark(), ""),
                TimeSupport.toOffsetDateTime(policy.getCreatedAt()),
                TimeSupport.toOffsetDateTime(policy.getUpdatedAt()));
    }
}
