package com.ruoyi.front.web;

import com.ruoyi.api.wechat.exception.WechatApiException;
import com.ruoyi.front.exception.MiniApiException;
import com.ruoyi.pets.domain.PetsErrorCode;
import com.ruoyi.pets.exception.PetsBusinessException;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * 小程序 API 异常处理，与管理端 AjaxResult 隔离。
 */
@RestControllerAdvice(basePackages = "com.ruoyi.front")
public class FrontGlobalExceptionHandler
{
    private static final Logger LOG = LoggerFactory.getLogger(FrontGlobalExceptionHandler.class);

    @ExceptionHandler(MiniApiException.class)
    public ResponseEntity<MiniApiResponse<Void>> handleMiniApiException(MiniApiException e)
    {
        return ResponseEntity.status(e.getHttpStatus())
                .body(MiniApiResponse.fail(e.getCode(), e.getMessage()));
    }

    @ExceptionHandler(WechatApiException.class)
    public ResponseEntity<MiniApiResponse<Void>> handleWechatApiException(WechatApiException e)
    {
        HttpStatus status = switch (e.getCode())
        {
            case 1101, 1201 -> HttpStatus.BAD_REQUEST;
            case 1102, 1202 -> HttpStatus.SERVICE_UNAVAILABLE;
            default -> HttpStatus.BAD_GATEWAY;
        };
        return ResponseEntity.status(status).body(MiniApiResponse.fail(e.getCode(), e.getMessage()));
    }

    @ExceptionHandler(PetsBusinessException.class)
    public ResponseEntity<MiniApiResponse<Void>> handlePetsBusinessException(PetsBusinessException e)
    {
        HttpStatus status = switch (e.getCode())
        {
            case PetsErrorCode.UNAUTHORIZED -> HttpStatus.UNAUTHORIZED;
            case PetsErrorCode.FORBIDDEN,
                    PetsErrorCode.CONTENT_UNAVAILABLE,
                    PetsErrorCode.NOT_PET_OWNER -> HttpStatus.FORBIDDEN;
            case PetsErrorCode.POST_NOT_FOUND,
                    PetsErrorCode.VOTE_NOT_FOUND,
                    PetsErrorCode.PET_NOT_FOUND,
                    PetsErrorCode.USER_NOT_FOUND,
                    PetsErrorCode.POLICY_NOT_FOUND,
                    PetsErrorCode.TIMELINE_EVENT_NOT_FOUND,
                    PetsErrorCode.TIMELINE_SPACETIME_GROUP_NOT_FOUND -> HttpStatus.NOT_FOUND;
            case PetsErrorCode.CONTENT_STATE_CONFLICT,
                    PetsErrorCode.CONTENT_REVIEW_STATE_INVALID,
                    PetsErrorCode.VOTE_CLOSED,
                    PetsErrorCode.VOTE_ALREADY_SUBMITTED,
                    PetsErrorCode.PET_LIMIT_REACHED,
                    PetsErrorCode.PET_MEMBER_LIMIT_REACHED,
                    PetsErrorCode.TIMELINE_SPACETIME_SOURCE_INVALID -> HttpStatus.CONFLICT;
            case PetsErrorCode.AVATAR_RENDER_UNAVAILABLE,
                    PetsErrorCode.MBTI_CONTENT_UNAVAILABLE -> HttpStatus.SERVICE_UNAVAILABLE;
            case PetsErrorCode.INVALID_ARGUMENT,
                    PetsErrorCode.INVALID_MEDIA,
                    PetsErrorCode.INVALID_REPORT,
                    PetsErrorCode.INVALID_VOTE_OPTION,
                    PetsErrorCode.INVALID_VOTE_REASON,
                    PetsErrorCode.INVALID_AVATAR_CONFIG,
                    PetsErrorCode.INVALID_THEME_PRESET,
                    PetsErrorCode.MBTI_RESULT_INVALID,
                    PetsErrorCode.MBTI_CATEGORY_UNSUPPORTED,
                    PetsErrorCode.ADMIN_CANNOT_LEAVE -> HttpStatus.BAD_REQUEST;
            default -> HttpStatus.INTERNAL_SERVER_ERROR;
        };
        return ResponseEntity.status(status)
                .body(MiniApiResponse.fail(e.getCode(), e.getMessage()));
    }

    @ExceptionHandler({ MethodArgumentNotValidException.class, ConstraintViolationException.class,
            HttpMessageNotReadableException.class, MissingServletRequestParameterException.class,
            IllegalArgumentException.class })
    public ResponseEntity<MiniApiResponse<Void>> handleBadRequest(Exception e)
    {
        return ResponseEntity.badRequest().body(MiniApiResponse.fail(1001, "请求参数错误"));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<MiniApiResponse<Void>> handleException(Exception e)
    {
        LOG.error("小程序 API 处理失败", e);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(MiniApiResponse.fail(5000, "服务内部错误"));
    }
}
