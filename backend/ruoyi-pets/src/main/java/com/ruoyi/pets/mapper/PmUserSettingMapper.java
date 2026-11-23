package com.ruoyi.pets.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruoyi.pets.domain.entity.PmUserSetting;
import java.time.LocalDateTime;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

/**
 * 小程序用户可扩展设置 Mapper。
 */
public interface PmUserSettingMapper extends BaseMapper<PmUserSetting>
{
    /**
     * 覆盖写入主题键。
     *
     * <p>必须显式 SET：MyBatis-Plus 的 `updateById` 默认忽略 `null` 字段，
     * 「清空主题」会被静默丢弃，端上表现为「清空后刷新又回来了」。</p>
     *
     * @param userId 用户 ID
     * @param themeKey 主题稳定键，允许为 null（表示清空）
     * @param updatedAt 更新时间
     * @return 影响行数
     */
    @Update("""
            UPDATE pm_user_setting
            SET theme_key = #{themeKey}, updated_at = #{updatedAt}
            WHERE user_id = #{userId}
            """)
    int updateTheme(
            @Param("userId") long userId,
            @Param("themeKey") String themeKey,
            @Param("updatedAt") LocalDateTime updatedAt);
}
