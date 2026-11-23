package com.ruoyi.pets.service.setting;

import com.ruoyi.pets.domain.PetsErrorCode;
import com.ruoyi.pets.domain.entity.PmUserSetting;
import com.ruoyi.pets.domain.result.UserSettingView;
import com.ruoyi.pets.exception.PetsBusinessException;
import com.ruoyi.pets.mapper.PmUserSettingMapper;
import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 小程序用户可扩展设置（契约 §5.4.1）：主题等偏好独立成资源，不混进用户资料。
 *
 * <p>服务端只校验并保存稳定键，不保存颜色值、不推导色阶。登记 10 个主题键，
 * 当前只放行已通过前端验收的 4 套；其余键保留，前端精修后再放开。</p>
 */
@Service
public class UserSettingService
{
    /** 已登记的全部主题键，键值来自前端完整令牌包，后端只认稳定键。 */
    private static final List<String> REGISTERED_THEME_KEYS = List.of(
            "theme-01", "theme-02", "theme-03", "theme-04", "theme-05",
            "theme-06", "theme-07", "theme-08", "theme-09", "theme-10");

    /** 当前允许写入的主题键：原陶红、黑玫红暗色、深蓝米白、凡戴克棕。 */
    private static final Set<String> ENABLED_THEME_KEYS = new LinkedHashSet<>(List.of(
            "theme-01", "theme-02", "theme-03", "theme-09"));

    private final PmUserSettingMapper userSettingMapper;

    public UserSettingService(PmUserSettingMapper userSettingMapper)
    {
        this.userSettingMapper = userSettingMapper;
    }

    /**
     * 读取当前用户设置。
     *
     * @param userId 小程序用户 ID
     * @return 设置视图；尚未落库时返回全默认值，不抛错
     */
    public UserSettingView get(long userId)
    {
        PmUserSetting setting = userSettingMapper.selectById(userId);
        return setting == null ? UserSettingView.empty() : toView(setting);
    }

    /**
     * 部分更新当前用户设置。
     *
     * <p>`themeKey` 为 null 表示本次不改主题；传空字符串表示清空服务端选择（回到客户端本地主题）。</p>
     *
     * @param userId 小程序用户 ID
     * @param themeKey 主题稳定键，可为 null
     * @return 更新后的完整设置
     */
    @Transactional
    public UserSettingView update(long userId, String themeKey)
    {
        PmUserSetting setting = userSettingMapper.selectById(userId);
        boolean absent = setting == null;
        if (absent)
        {
            setting = new PmUserSetting();
            setting.setUserId(userId);
        }
        if (themeKey == null)
        {
            // 没有 themeKey 字段就是「不改主题」，连 updated_at 都不动。
            return toView(setting);
        }
        String normalized = normalizeThemeKey(themeKey);
        LocalDateTime now = LocalDateTime.now();
        setting.setThemeKey(normalized);
        setting.setUpdatedAt(now);
        if (absent)
        {
            setting.setCreatedAt(now);
            userSettingMapper.insert(setting);
            return toView(setting);
        }
        // 走显式 SET 的 update：updateById 默认忽略 null 字段，
        // 清空主题会被静默丢弃，端上表现为「清空后刷新又回来了」。
        userSettingMapper.updateTheme(userId, normalized, now);
        return toView(setting);
    }

    /** 当前可写入的主题键，供接口说明与管理端排查共用。 */
    public static List<String> enabledThemeKeys()
    {
        return List.copyOf(ENABLED_THEME_KEYS);
    }

    private UserSettingView toView(PmUserSetting setting)
    {
        return new UserSettingView(setting.getThemeKey());
    }

    private String normalizeThemeKey(String themeKey)
    {
        String normalized = themeKey.trim().toLowerCase(Locale.ROOT);
        if (normalized.isEmpty())
        {
            // 显式清空：回到客户端本地主题，服务端不再覆盖。
            return null;
        }
        if (!REGISTERED_THEME_KEYS.contains(normalized))
        {
            throw new PetsBusinessException(PetsErrorCode.INVALID_THEME_PRESET,
                    "主题键未登记：" + normalized);
        }
        if (!ENABLED_THEME_KEYS.contains(normalized))
        {
            throw new PetsBusinessException(PetsErrorCode.INVALID_THEME_PRESET,
                    "主题暂未开放，当前可选：" + String.join("、", enabledThemeKeys()));
        }
        return Objects.requireNonNull(normalized);
    }
}
