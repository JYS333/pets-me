package com.ruoyi.pets.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 手机号加密配置（小程序认证与后台白名单共用同一套密钥）。
 *
 * <p>密钥只能来自环境变量或配置中心：小程序服务用 {@code RUOYI_FRONT_PHONE_AES_KEY} /
 * {@code RUOYI_FRONT_PHONE_HMAC_KEY} 注入，管理端用 {@code RUOYI_PHONE_AES_KEY} /
 * {@code RUOYI_PHONE_HMAC_KEY} 注入，两端必须是同一份值，否则手机号 HMAC 索引无法互通。</p>
 *
 * <p>沿用 {@code PetsProperties} 的 {@code @Component + @ConfigurationProperties} 写法，
 * 这样 {@code ruoyi-front} 和 {@code ruoyi-admin} 两边都能按组件扫描自动装配，不需要在启动类
 * 各自登记；密钥缺失在 {@link com.ruoyi.pets.security.PhoneCryptoService} 构造时立即失败。</p>
 */
@Component
@ConfigurationProperties(prefix = "pets.phone.crypto")
public class PhoneCryptoProperties
{
    /** Base64 编码的 AES-256 密钥 */
    private String aesKey;
    /** Base64 编码的 HMAC-SHA256 密钥 */
    private String hmacKey;

    public String getAesKey()
    {
        return aesKey;
    }

    public void setAesKey(String aesKey)
    {
        this.aesKey = aesKey;
    }

    public String getHmacKey()
    {
        return hmacKey;
    }

    public void setHmacKey(String hmacKey)
    {
        this.hmacKey = hmacKey;
    }
}
