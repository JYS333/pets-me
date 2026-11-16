package com.ruoyi.front.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Collections;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * 小程序 token 认证过滤器。
 */
@Component
public class FrontAuthenticationFilter extends OncePerRequestFilter
{
    private final IMiniProgramTokenService tokenService;
    private final FrontAuthenticationEntryPoint authenticationEntryPoint;

    public FrontAuthenticationFilter(
            IMiniProgramTokenService tokenService,
            FrontAuthenticationEntryPoint authenticationEntryPoint)
    {
        this.tokenService = tokenService;
        this.authenticationEntryPoint = authenticationEntryPoint;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException
    {
        FrontLoginUser loginUser = tokenService.getLoginUser(request);
        String authorization = request.getHeader("Authorization");
        if (loginUser == null && authorization != null && !authorization.isBlank())
        {
            authenticationEntryPoint.commence(
                    request,
                    response,
                    new org.springframework.security.authentication.BadCredentialsException("invalid token"));
            return;
        }
        if (loginUser != null && SecurityContextHolder.getContext().getAuthentication() == null)
        {
            tokenService.verifyToken(loginUser);
            UsernamePasswordAuthenticationToken authentication =
                    new UsernamePasswordAuthenticationToken(loginUser, null, Collections.emptyList());
            authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
            SecurityContextHolder.getContext().setAuthentication(authentication);
        }
        filterChain.doFilter(request, response);
    }
}
