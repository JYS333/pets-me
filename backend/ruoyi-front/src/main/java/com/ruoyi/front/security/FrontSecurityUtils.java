package com.ruoyi.front.security;

import com.ruoyi.front.exception.MiniApiException;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * 小程序登录用户上下文工具。
 */
public final class FrontSecurityUtils
{
    private FrontSecurityUtils()
    {
    }

    public static FrontLoginUser getLoginUser()
    {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof FrontLoginUser loginUser))
        {
            throw new MiniApiException(1002, "登录状态已过期", HttpStatus.UNAUTHORIZED);
        }
        return loginUser;
    }

    public static FrontLoginUser getLoginUserOrNull()
    {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof FrontLoginUser loginUser))
        {
            return null;
        }
        return loginUser;
    }

    public static Long getUserIdOrNull()
    {
        FrontLoginUser loginUser = getLoginUserOrNull();
        return loginUser == null ? null : loginUser.getUserId();
    }
}
