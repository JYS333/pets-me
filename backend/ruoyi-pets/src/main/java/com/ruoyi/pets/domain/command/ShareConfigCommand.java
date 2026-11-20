package com.ruoyi.pets.domain.command;

/**
 * 管理端新增或编辑分享配置的请求体。
 *
 * @param configKey 页面唯一配置键
 * @param pageName 页面名称，供管理端辨识
 * @param enabled 是否允许分享；null 按启用处理
 * @param title 分享标题
 * @param imageUrl 分享图片地址，可为本端静态资源或业务图片地址
 * @param link 小程序站内链接
 * @param remark 管理备注
 */
public record ShareConfigCommand(
        String configKey,
        String pageName,
        Boolean enabled,
        String title,
        String imageUrl,
        String link,
        String remark)
{
}
