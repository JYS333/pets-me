package com.ruoyi.pets.domain.result;

/**
 * 小程序用户可扩展设置响应（契约 §5.4.1）。
 *
 * @param themeKey 主题稳定键；null 表示用户尚未在服务端选择，客户端保留本地主题
 */
public record UserSettingView(String themeKey)
{
    /** 尚未落库的用户：设置全部为默认值。 */
    public static UserSettingView empty()
    {
        return new UserSettingView(null);
    }
}
