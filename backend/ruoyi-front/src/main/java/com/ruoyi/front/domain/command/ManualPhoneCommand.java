package com.ruoyi.front.domain.command;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/**
 * 白名单手机号手工认证命令。
 *
 * <p>当前阶段小程序不使用微信手机号快速认证，用户手工填写 11 位大陆手机号，
 * 由服务端校验白名单、账号状态和手机号唯一性。</p>
 *
 * @param phone 大陆 11 位手机号
 */
public record ManualPhoneCommand(
        @NotBlank(message = "手机号不能为空")
        @Pattern(regexp = ManualPhoneCommand.MAINLAND_PHONE_PATTERN, message = "请输入正确的11位大陆手机号")
        String phone)
{
    /** 大陆 11 位手机号规则，与小程序输入框校验保持一致。 */
    public static final String MAINLAND_PHONE_PATTERN = "^1[3-9]\\d{9}$";

    @Override
    public String toString()
    {
        return "ManualPhoneCommand[phone=***]";
    }
}
