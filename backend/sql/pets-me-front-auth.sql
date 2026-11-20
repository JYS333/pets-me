-- Pets Me 小程序登录与手机号授权基础表
-- 执行前请确认目标库和字符集。

CREATE TABLE IF NOT EXISTS `pm_user` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `app_id` VARCHAR(64) NOT NULL COMMENT '小程序 AppID',
  `openid` VARCHAR(64) NOT NULL COMMENT '微信小程序 openid',
  `unionid` VARCHAR(64) DEFAULT NULL COMMENT '微信开放平台 unionid，可空',
  `status` TINYINT NOT NULL DEFAULT 0 COMMENT '状态：0 正常，1 禁用',
  `created_by` BIGINT DEFAULT NULL COMMENT '创建人用户ID；系统自动创建时为空',
  `updated_by` BIGINT DEFAULT NULL COMMENT '最后修改人用户ID；系统自动更新时为空',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  `last_login_at` DATETIME(3) DEFAULT NULL COMMENT '最近登录时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_pm_user_app_openid` (`app_id`, `openid`),
  KEY `idx_pm_user_unionid` (`unionid`),
  KEY `idx_pm_user_status` (`status`, `id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='小程序用户';

CREATE TABLE IF NOT EXISTS `pm_user_phone` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `user_id` BIGINT NOT NULL COMMENT 'pm_user.id',
  `country_code` VARCHAR(8) NOT NULL COMMENT '手机号国家码',
  `phone_ciphertext` TEXT NOT NULL COMMENT 'AES-GCM 密文',
  `phone_hash` CHAR(64) NOT NULL COMMENT 'HMAC-SHA256 索引',
  `authorized_at` DATETIME(3) NOT NULL COMMENT '最近授权时间',
  `created_by` BIGINT DEFAULT NULL COMMENT '创建人用户ID；系统自动创建时为空',
  `updated_by` BIGINT DEFAULT NULL COMMENT '最后修改人用户ID；系统自动更新时为空',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_pm_user_phone_user_id` (`user_id`),
  -- 一个手机号只能绑定一个账号：唯一索引是并发绑定的最终兜底
  UNIQUE KEY `uk_pm_user_phone_hash` (`phone_hash`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='小程序用户已验证手机号';

-- 手机号认证审计：手工白名单认证与微信快速认证共用。
-- 只保存脱敏手机号与 HMAC 索引，禁止落明文；失败尝试同样记录，便于排查白名单和风控问题。
CREATE TABLE IF NOT EXISTS `pm_phone_auth_logs` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `user_id` BIGINT DEFAULT NULL COMMENT 'pm_user.id；未取得用户身份时为空',
  `channel` VARCHAR(16) NOT NULL COMMENT '认证渠道：manual 白名单手工认证、wechat 微信快速认证',
  `country_code` VARCHAR(8) NOT NULL DEFAULT '86' COMMENT '手机号国家码',
  `phone_masked` VARCHAR(32) NOT NULL DEFAULT '' COMMENT '脱敏手机号，禁止保存明文',
  `phone_hash` CHAR(64) DEFAULT NULL COMMENT 'HMAC-SHA256 索引，用于审计比对，不含明文',
  `result` VARCHAR(24) NOT NULL COMMENT '结果：success/not_whitelisted/manual_disabled/invalid_format/account_disabled/phone_taken/error',
  `reason` VARCHAR(255) NOT NULL DEFAULT '' COMMENT '可直接展示或运维排查的原因',
  `client_ip` VARCHAR(64) NOT NULL DEFAULT '' COMMENT '请求来源 IP，仅用于安全审计',
  `created_by` BIGINT DEFAULT NULL COMMENT '操作人用户ID；系统自动记录时为空',
  `updated_by` BIGINT DEFAULT NULL COMMENT '最后修改人用户ID；系统自动记录时为空',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_pm_phone_auth_logs_user` (`user_id`, `created_at` DESC, `id` DESC),
  KEY `idx_pm_phone_auth_logs_phone_hash` (`phone_hash`, `created_at` DESC),
  KEY `idx_pm_phone_auth_logs_result` (`result`, `created_at` DESC)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='手机号认证审计日志';

-- 白名单手机号：管理端可维护，服务端只保存密文 + HMAC 索引 + 脱敏值，禁止落明文。
-- 手工认证判定 = 本表启用且未过期的号码 ∪ 环境变量应急白名单（front.phone.manual-auth.whitelist）。
CREATE TABLE IF NOT EXISTS `pm_phone_whitelist` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `country_code` VARCHAR(8) NOT NULL DEFAULT '86' COMMENT '手机号国家码',
  `phone_ciphertext` TEXT NOT NULL COMMENT 'AES-GCM 密文，管理端不返回明文',
  `phone_hash` CHAR(64) NOT NULL COMMENT 'HMAC-SHA256 索引，用于精确匹配',
  `phone_masked` VARCHAR(32) NOT NULL COMMENT '脱敏手机号，管理端列表展示',
  `remark` VARCHAR(255) NOT NULL DEFAULT '' COMMENT '备注：用途或申请人',
  `enabled` TINYINT(1) NOT NULL DEFAULT 1 COMMENT '是否启用：1 启用，0 停用',
  `expires_at` DATETIME(3) DEFAULT NULL COMMENT '过期时间，空表示长期有效',
  `created_by` BIGINT DEFAULT NULL COMMENT '创建人（管理端用户ID）',
  `updated_by` BIGINT DEFAULT NULL COMMENT '最后修改人（管理端用户ID）',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_pm_phone_whitelist_hash` (`phone_hash`),
  KEY `idx_pm_phone_whitelist_enabled` (`enabled`, `expires_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='白名单手机号（手工认证）';

-- 小程序用户封禁/解封审计。管理端高风险操作必须记录原因、操作人和前后状态。
-- 状态值使用 active/disabled，与小程序 UserProfile.accountStatus 保持一致。
CREATE TABLE IF NOT EXISTS `pm_user_status_logs` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `user_id` BIGINT NOT NULL COMMENT '被操作的 pm_user.id',
  `before_status` VARCHAR(16) NOT NULL COMMENT '操作前状态：active/disabled',
  `after_status` VARCHAR(16) NOT NULL COMMENT '操作后状态：active/disabled',
  `reason` VARCHAR(200) NOT NULL COMMENT '操作原因，1-200 字',
  `operator_id` BIGINT NOT NULL COMMENT '管理端 sys_user.user_id',
  `operator_name` VARCHAR(64) NOT NULL COMMENT '管理端登录名快照',
  `created_by` BIGINT DEFAULT NULL COMMENT '创建人（管理端用户ID）',
  `updated_by` BIGINT DEFAULT NULL COMMENT '最后修改人（管理端用户ID）',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_pm_user_status_logs_user` (`user_id`, `created_at` DESC, `id` DESC),
  KEY `idx_pm_user_status_logs_operator` (`operator_id`, `created_at` DESC),
  CONSTRAINT `ck_pm_user_status_logs_before`
    CHECK (`before_status` IN ('active', 'disabled')),
  CONSTRAINT `ck_pm_user_status_logs_after`
    CHECK (`after_status` IN ('active', 'disabled')),
  CONSTRAINT `ck_pm_user_status_logs_changed`
    CHECK (`before_status` <> `after_status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='小程序用户封禁/解封审计日志';
