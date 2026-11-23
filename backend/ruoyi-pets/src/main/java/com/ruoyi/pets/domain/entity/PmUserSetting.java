package com.ruoyi.pets.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 小程序用户可扩展设置，对应 pm_user_setting（契约 §5.4.1）。
 *
 * <p>图标、主题等偏好放这张表，不混进 {@code pm_user_profile}；后续新增偏好继续加列，
 * 对外仍是同一个 `GET/PATCH /users/me/settings` 资源。主键即用户 ID，一人一行。</p>
 */
@Data
@TableName("pm_user_setting")
public class PmUserSetting implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 小程序用户 ID，引用 pm_user.id；一人一行，不做自增。 */
    @TableId(type = IdType.INPUT)
    private Long userId;
    /** 主题稳定键，如 theme-01；null 表示沿用客户端本地主题 */
    private String themeKey;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
