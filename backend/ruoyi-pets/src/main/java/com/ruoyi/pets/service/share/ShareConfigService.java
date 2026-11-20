package com.ruoyi.pets.service.share;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.ruoyi.pets.domain.command.ShareConfigCommand;
import com.ruoyi.pets.domain.entity.PmShareConfig;
import com.ruoyi.pets.domain.result.ShareConfigView;
import com.ruoyi.pets.mapper.PmShareConfigMapper;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 小程序固定页面分享配置的读取与后台维护。
 */
@Service
public class ShareConfigService
{
    private static final Pattern CONFIG_KEY = Pattern.compile("^[a-z][a-z0-9_]{1,63}$");
    private static final int PAGE_NAME_MAX_LENGTH = 64;
    private static final int TITLE_MAX_LENGTH = 64;
    private static final int IMAGE_URL_MAX_LENGTH = 500;
    private static final int LINK_MAX_LENGTH = 255;
    private static final int REMARK_MAX_LENGTH = 255;

    private final PmShareConfigMapper shareConfigMapper;

    public ShareConfigService(PmShareConfigMapper shareConfigMapper)
    {
        this.shareConfigMapper = shareConfigMapper;
    }

    /**
     * 按配置键读取小程序分享配置。
     *
     * <p>停用配置仍返回 enabled=false，让客户端关闭当前页分享菜单；
     * 配置不存在时返回 null，客户端继续使用本地默认分享信息。</p>
     *
     * @param configKey 页面配置键
     * @return 分享配置或 null
     */
    public ShareConfigView getPublic(String configKey)
    {
        String normalizedKey = normalizeConfigKey(configKey);
        PmShareConfig config = findByKey(normalizedKey);
        if (config == null)
        {
            return null;
        }
        return new ShareConfigView(
                config.getConfigKey(),
                Boolean.TRUE.equals(config.getEnabled()),
                config.getTitle(),
                config.getImageUrl(),
                config.getLinkPath());
    }

    /** 管理端全量列表，按配置键稳定排序。 */
    public List<PmShareConfig> listAll()
    {
        return shareConfigMapper.selectList(new LambdaQueryWrapper<PmShareConfig>()
                .orderByAsc(PmShareConfig::getConfigKey)
                .orderByAsc(PmShareConfig::getId));
    }

    public PmShareConfig getById(long id)
    {
        return shareConfigMapper.selectById(id);
    }

    /**
     * 新增固定页面分享配置。
     *
     * @param command 管理端请求
     * @param operatorId 管理端操作人
     * @return 新增后的记录
     */
    @Transactional
    public PmShareConfig create(ShareConfigCommand command, Long operatorId)
    {
        PmShareConfig entity = applyCommand(new PmShareConfig(), command, false);
        if (findByKey(entity.getConfigKey()) != null)
        {
            throw new IllegalArgumentException("分享配置键已存在");
        }
        LocalDateTime now = LocalDateTime.now();
        entity.setCreatedBy(operatorId);
        entity.setUpdatedBy(operatorId);
        entity.setCreatedAt(now);
        entity.setUpdatedAt(now);
        try
        {
            shareConfigMapper.insert(entity);
        }
        catch (DuplicateKeyException exception)
        {
            throw new IllegalArgumentException("分享配置键已存在");
        }
        return entity;
    }

    /**
     * 编辑分享配置。配置键创建后不可修改，避免线上页面在不知情时失去配置。
     *
     * @param id 记录 ID
     * @param command 管理端请求
     * @param operatorId 管理端操作人
     * @return 更新后的记录
     */
    @Transactional
    public PmShareConfig update(long id, ShareConfigCommand command, Long operatorId)
    {
        PmShareConfig entity = shareConfigMapper.selectById(id);
        if (entity == null)
        {
            throw new IllegalArgumentException("分享配置不存在");
        }
        applyCommand(entity, command, true);
        entity.setUpdatedBy(operatorId);
        entity.setUpdatedAt(LocalDateTime.now());
        shareConfigMapper.updateById(entity);
        return entity;
    }

    /** 物理删除，与项目其他业务表保持一致。 */
    @Transactional
    public void remove(long id)
    {
        shareConfigMapper.deleteById(id);
    }

    private PmShareConfig findByKey(String configKey)
    {
        return shareConfigMapper.selectOne(new LambdaQueryWrapper<PmShareConfig>()
                .eq(PmShareConfig::getConfigKey, configKey)
                .last("LIMIT 1"));
    }

    private PmShareConfig applyCommand(
            PmShareConfig entity,
            ShareConfigCommand command,
            boolean isUpdate)
    {
        if (command == null)
        {
            throw new IllegalArgumentException("分享配置不能为空");
        }
        String configKey = normalizeConfigKey(command.configKey());
        if (isUpdate && !Objects.equals(entity.getConfigKey(), configKey))
        {
            throw new IllegalArgumentException("分享配置键不可修改");
        }

        boolean enabled = command.enabled() == null || command.enabled();
        String pageName = requireText(command.pageName(), "页面名称", PAGE_NAME_MAX_LENGTH);
        String title = normalizeText(command.title(), TITLE_MAX_LENGTH);
        String imageUrl = normalizeText(command.imageUrl(), IMAGE_URL_MAX_LENGTH);
        String link = normalizeText(command.link(), LINK_MAX_LENGTH);
        String remark = normalizeText(command.remark(), REMARK_MAX_LENGTH);
        validateEnabledContent(enabled, title, link);

        entity.setConfigKey(configKey);
        entity.setPageName(pageName);
        entity.setEnabled(enabled);
        entity.setTitle(title);
        entity.setImageUrl(imageUrl);
        entity.setLinkPath(link);
        entity.setRemark(remark);
        return entity;
    }

    private String normalizeConfigKey(String value)
    {
        String normalized = requireText(value, "分享配置键", 64);
        if (!CONFIG_KEY.matcher(normalized).matches())
        {
            throw new IllegalArgumentException(
                    "分享配置键需以小写字母开头，只能包含小写字母、数字和下划线");
        }
        return normalized;
    }

    private String requireText(String value, String fieldName, int maxLength)
    {
        String normalized = normalizeText(value, maxLength);
        if (normalized.isEmpty())
        {
            throw new IllegalArgumentException(fieldName + "不能为空");
        }
        return normalized;
    }

    private String normalizeText(String value, int maxLength)
    {
        String normalized = value == null ? "" : value.trim();
        if (normalized.length() > maxLength)
        {
            throw new IllegalArgumentException("字段长度不能超过 " + maxLength + " 个字符");
        }
        return normalized;
    }

    private void validateEnabledContent(boolean enabled, String title, String link)
    {
        if (!enabled)
        {
            return;
        }
        if (title.isEmpty())
        {
            throw new IllegalArgumentException("启用分享时，分享标题不能为空");
        }
        if (link.isEmpty())
        {
            throw new IllegalArgumentException("启用分享时，小程序链接不能为空");
        }
        if (!link.startsWith("/") || link.startsWith("//"))
        {
            throw new IllegalArgumentException("小程序链接必须以单个 / 开头");
        }
    }
}
