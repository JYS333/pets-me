package com.ruoyi.front.domain.command;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * 用户注册命令：手机号必填，昵称必填，性别与城市选填。
 *
 * @param phone 中国大陆 11 位手机号
 * @param nickname 昵称，1-20 字符
 * @param gender 性别：0 不公开、1 男、2 女；不传按 0 处理
 * @param city 城市，最多 32 字符，可空
 */
public record RegisterCommand(
        @NotBlank(message = "手机号不能为空")
        @Pattern(regexp = "^1[3-9]\\d{9}$", message = "请输入正确的11位大陆手机号")
        String phone,
        @NotBlank(message = "昵称不能为空")
        @Size(max = 20, message = "昵称最多 20 个字符")
        String nickname,
        @Min(value = 0, message = "性别取值非法")
        @Max(value = 2, message = "性别取值非法")
        Integer gender,
        @Size(max = 32, message = "城市最多 32 个字符")
        String city)
{
    @Override
    public String toString()
    {
        return "RegisterCommand[phone=***, nickname=***, gender=" + gender + ", city=" + city + "]";
    }
}
