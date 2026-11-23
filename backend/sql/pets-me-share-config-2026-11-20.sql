-- Pets Me 固定页面分享配置。
-- 动态内容页仍由小程序按帖子、投票、宠物或个人主页字段生成分享信息。

CREATE TABLE IF NOT EXISTS `pm_share_config` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `config_key` VARCHAR(64) NOT NULL COMMENT '页面唯一配置键，例如 share-home',
  `page_name` VARCHAR(64) NOT NULL COMMENT '页面名称，供管理端辨识',
  `enabled` TINYINT(1) NOT NULL DEFAULT 1 COMMENT '是否允许分享：1 允许，0 关闭',
  `title` VARCHAR(64) NOT NULL DEFAULT '' COMMENT '分享标题',
  `image_url` VARCHAR(500) NOT NULL DEFAULT '' COMMENT '分享图片地址，可为端内静态路径或业务图片地址',
  `link_path` VARCHAR(255) NOT NULL DEFAULT '' COMMENT '小程序站内页面路径，可携带固定 query',
  `remark` VARCHAR(255) NOT NULL DEFAULT '' COMMENT '管理备注',
  `created_by` BIGINT DEFAULT NULL COMMENT '创建人（管理端用户ID）',
  `updated_by` BIGINT DEFAULT NULL COMMENT '最后修改人（管理端用户ID）',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_pm_share_config_key` (`config_key`),
  KEY `idx_pm_share_config_enabled` (`enabled`, `id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='小程序固定页面分享配置';

-- 修正早期错误 key，同时保留已手动维护的标题、图片和链接。
UPDATE `pm_share_config` AS legacy
LEFT JOIN `pm_share_config` AS current_config
  ON current_config.`config_key` = 'share-home'
SET legacy.`config_key` = 'share-home'
WHERE legacy.`config_key` = 'community_home'
  AND current_config.`id` IS NULL;

DELETE legacy
FROM `pm_share_config` AS legacy
INNER JOIN `pm_share_config` AS current_config
  ON current_config.`config_key` = 'share-home'
WHERE legacy.`config_key` = 'community_home';

UPDATE `pm_share_config` AS legacy
LEFT JOIN `pm_share_config` AS current_config
  ON current_config.`config_key` = 'share-mine'
SET legacy.`config_key` = 'share-mine'
WHERE legacy.`config_key` = 'mine_home'
  AND current_config.`id` IS NULL;

DELETE legacy
FROM `pm_share_config` AS legacy
INNER JOIN `pm_share_config` AS current_config
  ON current_config.`config_key` = 'share-mine'
WHERE legacy.`config_key` = 'mine_home';

INSERT IGNORE INTO `pm_share_config` (
  `config_key`, `page_name`, `enabled`, `title`, `image_url`, `link_path`,
  `remark`, `created_by`, `updated_by`, `created_at`, `updated_at`
) VALUES
  ('share-home', '社区首页', 1, 'Pets Me｜小世界，大陪伴。',
   '/static/images/share-default.jpg', '/pages/community/index',
   '社区首页默认分享配置', NULL, NULL, CURRENT_TIMESTAMP(3), CURRENT_TIMESTAMP(3)),
  ('share-mine', '我的页', 1, 'Pets Me｜记录你和宠物的小世界。',
   '/static/images/share-default.jpg', '/pages/mine/index',
   '我的页默认分享配置', NULL, NULL, CURRENT_TIMESTAMP(3), CURRENT_TIMESTAMP(3));
