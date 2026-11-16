package com.ruoyi.api.wechat.exception;

/**
 * 微信外部接口异常，只向业务层暴露稳定错误码。
 */
public class WechatApiException extends RuntimeException
{
    private final int code;

    public WechatApiException(int code, String message)
    {
        super(message);
        this.code = code;
    }

    public WechatApiException(int code, String message, Throwable cause)
    {
        super(message, cause);
        this.code = code;
    }

    public int getCode()
    {
        return code;
    }
}
