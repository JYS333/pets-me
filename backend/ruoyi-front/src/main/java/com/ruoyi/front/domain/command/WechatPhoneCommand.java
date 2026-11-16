package com.ruoyi.front.domain.command;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 微信手机号授权命令。
 *
 * @param code getPhoneNumber 事件返回的一次性 code
 */
public record WechatPhoneCommand(
        @NotBlank(message = "code 不能为空")
        @Size(max = 128, message = "code 长度不能超过 128")
        String code)
{
    @Override
    public String toString()
    {
        return "WechatPhoneCommand[code=***]";
    }
}
