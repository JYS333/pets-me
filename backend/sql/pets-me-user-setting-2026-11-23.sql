-- Pets Me 用户可扩展设置（契约 v0.22 §5.4.1）。
-- 独立资源，不与 pm_user_profile 混用；后续主题以外的偏好继续在本表加列。
-- 全新库由 sql/pets-me-community.sql 建表；本脚本供存量库执行，可重复执行。

CREATE TABLE IF NOT EXISTS `pm_user_setting` (
  `user_id` BIGINT NOT NULL COMMENT '小程序用户ID，引用 pm_user.id',
  `theme_key` VARCHAR(32) DEFAULT NULL COMMENT '主题稳定键，如 theme-01；NULL 表示沿用本地默认',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (`user_id`),
  CONSTRAINT `ck_pm_user_setting_theme`
    CHECK (`theme_key` IS NULL
      OR `theme_key` REGEXP '^theme-(0[1-9]|10)$')
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='小程序用户可扩展设置（主题等）';
