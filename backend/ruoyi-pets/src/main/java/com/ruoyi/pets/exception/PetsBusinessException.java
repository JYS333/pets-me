package com.ruoyi.pets.exception;

public class PetsBusinessException extends RuntimeException
{
    private final int code;

    public PetsBusinessException(int code, String message)
    {
        super(message);
        this.code = code;
    }

    public PetsBusinessException(int code, String message, Throwable cause)
    {
        super(message, cause);
        this.code = code;
    }

    public int getCode()
    {
        return code;
    }
}
