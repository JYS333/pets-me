package com.ruoyi.front.web;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * 小程序统一响应。
 *
 * @param code 业务码，0 表示成功
 * @param msg 脱敏提示
 * @param data 响应数据
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record MiniApiResponse<T>(int code, String msg, T data)
{
    public static <T> MiniApiResponse<T> success(T data)
    {
        return new MiniApiResponse<>(0, "success", data);
    }

    public static <T> MiniApiResponse<T> fail(int code, String message)
    {
        return new MiniApiResponse<>(code, message, null);
    }
}
