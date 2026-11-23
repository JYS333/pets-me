package com.ruoyi.front.service.auth;

import com.ruoyi.front.domain.command.DevLoginCommand;
import com.ruoyi.front.domain.command.ManualPhoneCommand;
import com.ruoyi.front.domain.command.RegisterCommand;
import com.ruoyi.front.domain.command.WechatLoginCommand;
import com.ruoyi.front.domain.command.WechatPhoneCommand;
import com.ruoyi.front.domain.response.DevLoginResponse;
import com.ruoyi.front.domain.response.TokenResponse;
import com.ruoyi.front.domain.response.WechatLoginResponse;
import com.ruoyi.front.domain.response.WechatPhoneResponse;
import com.ruoyi.pets.domain.result.CommunityResponses.UserProfile;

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
     * 微信 code 换取带有效期的 Token：只签发凭证，不返回注册状态和用户资料。
     *
     * @param command 登录命令
     * @return Token 与绝对到期时间
     */
    TokenResponse token(WechatLoginCommand command);

    /**
     * 联调专用登录：跳过微信 code，直接用 openid/unionid 查建账号并签发 Token。
     *
     * <p>入口由 {@code front.dev-login.enabled} 控制，默认关闭；仅用于接口联调和自动化验证。</p>
     *
     * @param command 联调登录命令
     * @return Token 与账号身份信息
     */
    DevLoginResponse devLogin(DevLoginCommand command);

    /**
     * 用户注册：手机号必填，昵称必填，性别与城市选填；已注册用户重复提交保持幂等。
     *
     * @param userId 从小程序认证上下文获取的用户 ID
     * @param command 注册命令
     * @param clientIp 请求来源 IP，仅用于审计
     * @return 注册后的完整用户资料
     */
    UserProfile register(long userId, RegisterCommand command, String clientIp);

    /**
     * 为当前已认证用户授权并保存微信手机号。
     *
     * @param userId 从小程序认证上下文获取的用户 ID
     * @param command 手机号授权命令
     * @param clientIp 请求来源 IP，仅用于审计
     * @return 脱敏手机号授权结果
     */
    WechatPhoneResponse authorizePhone(long userId, WechatPhoneCommand command, String clientIp);

    /**
     * 白名单手机号手工认证：校验格式、白名单、账号状态和手机号唯一性后绑定手机号。
     *
     * @param userId 从小程序认证上下文获取的用户 ID
     * @param command 手工认证命令
     * @param clientIp 请求来源 IP，仅用于审计
     * @return 脱敏手机号授权结果，与微信快速认证响应一致
     */
    WechatPhoneResponse authorizePhoneManually(long userId, ManualPhoneCommand command, String clientIp);
}
