package com.ruoyi.front.security;

import com.ruoyi.front.config.FrontManualPhoneAuthProperties;
import com.ruoyi.front.config.FrontUserRegistrationProperties;
import com.ruoyi.pets.service.auth.PhoneWhitelistService;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * 白名单手机号判定。
 *
 * <p>白名单有两个来源，命中任意一个即可通过：</p>
 * <ol>
 *   <li><b>数据库白名单</b> {@code pm_phone_whitelist}：常态维护入口，由管理端「手机号白名单」页面增删改；</li>
 *   <li><b>环境变量白名单</b> {@code front.phone.manual-auth.whitelist}：应急/兜底通道，
 *       用于管理端不可用时临时放行，默认留空。</li>
 * </ol>
 *
 * <p>手机号是否允许手工认证只能由服务端判断，任何接口响应都不得下发明文白名单。</p>
 */
@Component
public class ManualPhoneWhitelist
{
    private static final Logger LOG = LoggerFactory.getLogger(ManualPhoneWhitelist.class);
    /** 大陆 11 位手机号：与小程序输入框、接口契约保持同一规则 */
    private static final Pattern MAINLAND_PHONE = Pattern.compile("^1[3-9]\\d{9}$");
    /** 分隔符：半角/全角逗号、分号与空白 */
    private static final Pattern SEPARATORS = Pattern.compile("[,;，；\\s]+");

    private final FrontManualPhoneAuthProperties properties;
    private final FrontUserRegistrationProperties registrationProperties;
    private final PhoneWhitelistService phoneWhitelistService;
    private final Set<String> envPhones;

    public ManualPhoneWhitelist(
            FrontManualPhoneAuthProperties properties,
            FrontUserRegistrationProperties registrationProperties,
            PhoneWhitelistService phoneWhitelistService)
    {
        this.properties = properties;
        this.registrationProperties = registrationProperties;
        this.phoneWhitelistService = phoneWhitelistService;
        this.envPhones = parse(properties.getWhitelist());
        LOG.info("用户注册白名单配置已加载: registerEnabled={}, legacyEnabled={}, 环境变量白名单数量={}, 数据库白名单由管理端维护",
                registrationProperties.isEnabled(), properties.isEnabled(), envPhones.size());
    }

    /**
     * 注册入口是否开启。
     *
     * <p>`front.user.register.enabled` 是契约主开关，旧配置 `front.phone.manual-auth.enabled`
     * 作为迁移期兼容开关，两者任一关闭都视为关闭入口。</p>
     */
    public boolean isEnabled()
    {
        return registrationProperties.isEnabled() && properties.isEnabled();
    }

    /** 环境变量白名单条目数量，仅用于日志与运维排查。 */
    public int envSize()
    {
        return envPhones.size();
    }

    /**
     * 判断手机号是否允许手工认证。
     *
     * @param phone 已规范化的大陆 11 位手机号
     * @return 入口开启且命中数据库白名单或环境变量白名单时为 true
     */
    public boolean isAllowed(String phone)
    {
        if (!isEnabled() || phone == null || phone.isBlank())
        {
            return false;
        }
        if (envPhones.contains(phone))
        {
            return true;
        }
        return phoneWhitelistService.isAllowed(phone);
    }

    /**
     * 解析环境变量白名单。
     *
     * <p>支持逗号、分号、空白混合分隔；非法项（长度或号段不符合大陆手机号规则）忽略，
     * 避免一处手误导致整个白名单不可用。</p>
     *
     * @param raw 原始配置串
     * @return 不可变的有序手机号集合
     */
    public static Set<String> parse(String raw)
    {
        if (raw == null || raw.isBlank())
        {
            return Collections.emptySet();
        }
        Set<String> parsed = new LinkedHashSet<>();
        for (String item : SEPARATORS.split(raw.trim()))
        {
            String value = item.trim();
            if (value.isEmpty())
            {
                continue;
            }
            if (!MAINLAND_PHONE.matcher(value).matches())
            {
                LOG.warn("环境变量白名单包含非法手机号，已忽略: 长度={}", value.length());
                continue;
            }
            parsed.add(value);
        }
        return Collections.unmodifiableSet(parsed);
    }
}
