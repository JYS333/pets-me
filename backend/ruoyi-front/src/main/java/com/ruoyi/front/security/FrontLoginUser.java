package com.ruoyi.front.security;

import java.io.Serializable;

/**
 * 小程序 Redis 登录态。
 */
public class FrontLoginUser implements Serializable
{
    private static final long serialVersionUID = 1L;

    private String tokenId;
    private Long userId;
    private String appId;
    private Long loginTime;
    private Long expireTime;
    private boolean phoneBound;
    private int status;

    public String getTokenId()
    {
        return tokenId;
    }

    public void setTokenId(String tokenId)
    {
        this.tokenId = tokenId;
    }

    public Long getUserId()
    {
        return userId;
    }

    public void setUserId(Long userId)
    {
        this.userId = userId;
    }

    public String getAppId()
    {
        return appId;
    }

    public void setAppId(String appId)
    {
        this.appId = appId;
    }

    public Long getLoginTime()
    {
        return loginTime;
    }

    public void setLoginTime(Long loginTime)
    {
        this.loginTime = loginTime;
    }

    public Long getExpireTime()
    {
        return expireTime;
    }

    public void setExpireTime(Long expireTime)
    {
        this.expireTime = expireTime;
    }

    public boolean isPhoneBound()
    {
        return phoneBound;
    }

    public void setPhoneBound(boolean phoneBound)
    {
        this.phoneBound = phoneBound;
    }

    public int getStatus()
    {
        return status;
    }

    public void setStatus(int status)
    {
        this.status = status;
    }
}
