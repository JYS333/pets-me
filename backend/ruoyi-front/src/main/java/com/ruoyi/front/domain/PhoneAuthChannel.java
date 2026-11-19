package com.ruoyi.front.domain;

import java.util.Locale;

/**
 * 手机号认证渠道。
 */
public enum PhoneAuthChannel
{
    /** 用户注册（`POST /auth/register`，当前小程序唯一注册入口） */
    REGISTER,
    /** 白名单手机号手工认证（旧入口，保留兼容） */
    MANUAL,
    /** 微信手机号快速认证（代码保留，小程序当前暂停使用） */
    WECHAT;

    /** 落库与日志使用的稳定小写标识。 */
    public String value()
    {
        return name().toLowerCase(Locale.ROOT);
    }
}
