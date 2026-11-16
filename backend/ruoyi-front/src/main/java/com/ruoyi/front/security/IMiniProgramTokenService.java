package com.ruoyi.front.security;

import jakarta.servlet.http.HttpServletRequest;

/**
 * 小程序独立 token 服务契约。
 *
 * <p>实现不得复用管理端 TokenService、LoginUser 或 login_tokens Redis key。</p>
 */
public interface IMiniProgramTokenService
{
    /**
     * 为小程序用户签发 token。
     *
     * @param loginUser 小程序登录用户
     * @return 原始 token 和过期时间
     */
    MiniProgramToken issue(FrontLoginUser loginUser);

    /**
     * 从请求头校验 token 并恢复小程序身份。
     *
     * @param request HTTP 请求
     * @return 小程序登录用户，token 不存在时返回 null
     */
    FrontLoginUser getLoginUser(HttpServletRequest request);

    /**
     * 在临近过期时刷新 Redis 登录态。
     *
     * @param loginUser 小程序登录用户
     */
    void verifyToken(FrontLoginUser loginUser);

    /**
     * 主动刷新登录态。
     *
     * @param loginUser 小程序登录用户
     */
    void refreshToken(FrontLoginUser loginUser);
}
