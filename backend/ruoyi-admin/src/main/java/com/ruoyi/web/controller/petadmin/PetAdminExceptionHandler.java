package com.ruoyi.web.controller.petadmin;

import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.pets.exception.PetsBusinessException;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * 宠物业务管理端接口的业务异常处理。
 *
 * <p>`PetsBusinessException` 是「运营填错了」而不是「服务坏了」：落到全局
 * `handleRuntimeException` 会返回 `code=500` 并把正常校验写进错误日志。这里优先拦截，
 * 统一按 `400` 返回业务提示，前端 `request` 拦截器会直接弹出 `msg`。</p>
 */
@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice(basePackages = "com.ruoyi.web.controller.petadmin")
public class PetAdminExceptionHandler
{
    @ExceptionHandler(PetsBusinessException.class)
    public AjaxResult handlePetsBusinessException(PetsBusinessException exception)
    {
        return AjaxResult.error(400, exception.getMessage());
    }
}
