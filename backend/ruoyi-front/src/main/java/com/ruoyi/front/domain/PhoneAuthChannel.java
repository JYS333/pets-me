package com.ruoyi.front.domain;

import java.util.Locale;

/**
 * 手机号认证渠道。
 */
public enum PhoneAuthChannel
{
    /** 白名单手机号手工认证（当前小程序唯一入口） */
    MANUAL,
    /** 微信手机号快速认证（代码保留，小程序当前暂停使用） */
    WECHAT;

    /** 落库与日志使用的稳定小写标识。 */
    public String value()
    {
        return name().toLowerCase(Locale.ROOT);
    }
}
