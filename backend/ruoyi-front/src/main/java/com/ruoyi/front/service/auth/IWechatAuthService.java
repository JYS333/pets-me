package com.ruoyi.front.service.auth;

import com.ruoyi.front.domain.command.WechatLoginCommand;
import com.ruoyi.front.domain.command.WechatPhoneCommand;
import com.ruoyi.front.domain.response.WechatLoginResponse;
import com.ruoyi.front.domain.response.WechatPhoneResponse;

/**
 * 微信小程序认证业务契约。
 */
public interface IWechatAuthService
{
    /**
     * 完成微信 code 登录并签发小程序 token。
     *
     * @param command 登录命令
     * @return 最小登录响应
     */
    WechatLoginResponse login(WechatLoginCommand command);

    /**
     * 为当前已认证用户授权并保存手机号。
     *
     * @param userId 从小程序认证上下文获取的用户 ID
     * @param command 手机号授权命令
     * @return 脱敏手机号授权结果
     */
    WechatPhoneResponse authorizePhone(long userId, WechatPhoneCommand command);
}
