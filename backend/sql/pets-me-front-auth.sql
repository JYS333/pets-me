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
  KEY `idx_pm_user_phone_hash` (`phone_hash`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='小程序用户已验证手机号';
