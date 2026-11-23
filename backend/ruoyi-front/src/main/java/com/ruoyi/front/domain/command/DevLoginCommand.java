package com.ruoyi.front.domain.command;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * 联调专用登录命令：用调用方给出的 {@code openid}/{@code unionid} 代替微信 code。
 *
 * <p>仅用于接口联调与自动化验证，入口默认关闭；{@code openid} 与 {@code unionid}
 * 会按与微信登录一致的方式写入 {@code pm_user}。</p>
 *
 * @param openid 小程序 openid，实测值形如 {@code oxpjnxcqGMapJg-qbgxU-0r0dSDI}
 * @param unionid 微信开放平台 unionid，可空
 * @param appId 小程序 AppID，留空使用服务端配置
 */
public record DevLoginCommand(
        @NotBlank(message = "openid 不能为空")
        @Size(max = 64, message = "openid 长度不能超过 64")
        @Pattern(regexp = "^[A-Za-z0-9_-]{4,64}$", message = "openid 只能包含字母、数字、下划线和连字符")
        String openid,
        @Size(max = 64, message = "unionid 长度不能超过 64")
        @Pattern(regexp = "^$|^[A-Za-z0-9_-]{4,64}$", message = "unionid 只能包含字母、数字、下划线和连字符")
        String unionid,
        @Size(max = 64, message = "appId 长度不能超过 64")
        String appId)
{
    @Override
    public String toString()
    {
        return "DevLoginCommand[openid=***, unionid=***, appId=" + appId + "]";
    }
}
