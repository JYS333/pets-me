package com.ruoyi.front.domain.query;

/**
 * 小程序账号实时安全状态。
 *
 * <p>`revoked=1` 表示账号已禁用，或当前登录态早于最近一次封禁/解封操作。</p>
 */
public class FrontUserSecurityState
{
    private Integer status;
    private Integer revoked;

    public Integer getStatus()
    {
        return status;
    }

    public void setStatus(Integer status)
    {
        this.status = status;
    }

    public Integer getRevoked()
    {
        return revoked;
    }

    public void setRevoked(Integer revoked)
    {
        this.revoked = revoked;
    }
}
