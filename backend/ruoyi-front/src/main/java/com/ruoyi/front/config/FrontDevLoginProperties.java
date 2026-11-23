package com.ruoyi.front.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 联调专用登录（跳过微信 code）配置。
 *
 * <p>该入口只为接口联调和自动化验证服务：不请求微信 {@code jscode2session}，直接用调用方给出的
 * {@code openid}/{@code unionid} 查建小程序账号并签发 Token。它绕过微信身份校验，
 * 因此默认关闭，且必须绑定 {@code front.dev-login.secret}，调用方要带
 * {@code X-Dev-Login-Secret} 请求头才会被受理；生产环境保持关闭。</p>
 */
@ConfigurationProperties(prefix = "front.dev-login")
public class FrontDevLoginProperties
{
    /** 联调登录开关；关闭时接口统一返回 403/1206，不暴露任何账号信息 */
    private boolean enabled = false;
    /** 联调登录密钥；为空视为未配置，即使开启入口也拒绝受理 */
    private String secret = "";
    /** 联调账号使用的 AppID；留空时回退到 {@code WECHAT_MINI_APP_ID} */
    private String appId = "";
    /** 是否允许为未注册过的 openid 自动建号；关闭后只允许登录已存在账号 */
    private boolean allowCreate = true;

    public boolean isEnabled()
    {
        return enabled;
    }

    public void setEnabled(boolean enabled)
    {
        this.enabled = enabled;
    }

    public String getSecret()
    {
        return secret == null ? "" : secret;
    }

    public void setSecret(String secret)
    {
        this.secret = secret == null ? "" : secret;
    }

    public String getAppId()
    {
        return appId == null ? "" : appId;
    }

    public void setAppId(String appId)
    {
        this.appId = appId == null ? "" : appId;
    }

    public boolean isAllowCreate()
    {
        return allowCreate;
    }

    public void setAllowCreate(boolean allowCreate)
    {
        this.allowCreate = allowCreate;
    }
}
