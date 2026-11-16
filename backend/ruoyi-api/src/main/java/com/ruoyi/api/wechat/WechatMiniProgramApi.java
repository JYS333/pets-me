package com.ruoyi.api.wechat;

import com.ruoyi.api.wechat.model.WechatCodeSession;
import com.ruoyi.api.wechat.model.WechatPhoneInfo;

/**
 * 微信小程序外部接口契约。
 *
 * <p>本接口只描述外部能力边界，不包含 HTTP 实现。实现类负责超时、Access Token
 * 缓存、微信错误码转换和敏感信息脱敏。</p>
 */
public interface WechatMiniProgramApi
{
    /**
     * 使用 wx.login 返回的一次性 code 换取微信会话身份。
     *
     * @param code 一次性登录 code
     * @return openid 和可选的 unionid；不得暴露 session_key
     */
    WechatCodeSession codeToSession(String code);

    /**
     * 使用手机号授权按钮返回的一次性 code 获取手机号。
     *
     * @param code 一次性手机号授权 code
     * @return 微信返回的手机号信息
     */
    WechatPhoneInfo getPhoneNumber(String code);
}
