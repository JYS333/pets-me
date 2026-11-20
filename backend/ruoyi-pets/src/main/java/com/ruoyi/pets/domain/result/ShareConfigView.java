package com.ruoyi.pets.domain.result;

/**
 * 小程序分享配置响应。
 *
 * @param configKey 页面唯一配置键
 * @param enabled 是否允许分享
 * @param title 分享标题
 * @param imageUrl 分享图片地址
 * @param link 小程序站内链接
 */
public record ShareConfigView(
        String configKey,
        boolean enabled,
        String title,
        String imageUrl,
        String link)
{
}
