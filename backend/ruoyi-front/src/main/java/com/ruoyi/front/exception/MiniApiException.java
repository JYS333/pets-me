package com.ruoyi.front.exception;

import org.springframework.http.HttpStatus;

/**
 * 小程序业务异常。
 */
public class MiniApiException extends RuntimeException
{
    private final int code;
    private final HttpStatus httpStatus;

    public MiniApiException(int code, String message, HttpStatus httpStatus)
    {
        super(message);
        this.code = code;
        this.httpStatus = httpStatus;
    }

    public int getCode()
    {
        return code;
    }

    public HttpStatus getHttpStatus()
    {
        return httpStatus;
    }
}
