package com.ruoyi.pets.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonIgnore;
import java.io.Serializable;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 白名单手机号（小程序手工认证），对应 pm_phone_whitelist。
 *
 * <p>只保存密文、HMAC 索引与脱敏值；管理端列表展示脱敏手机号，接口不返回任何明文。</p>
 */
@Data
@TableName("pm_phone_whitelist")
public class PmPhoneWhitelist implements Serializable
{
    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;
    private String countryCode;
    /** 手机号密文，管理端接口不返回 */
    @JsonIgnore
    private String phoneCiphertext;
    /** 手机号 HMAC 索引，管理端接口不返回 */
    @JsonIgnore
    private String phoneHash;
    private String phoneMasked;
    private String remark;
    private Boolean enabled;
    /** 过期时间，空表示长期有效 */
    private LocalDateTime expiresAt;
    private Long createdBy;
    private Long updatedBy;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
