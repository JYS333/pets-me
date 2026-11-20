-- Pets Me 页面图片配置（契约 v0.17）：按 key 配置一张或多张图片，供小程序首页/我的页分享图、Banner 等取用。
-- 适用已执行 sql/pets-me-community.sql 的现有业务库；本脚本可重复执行（CREATE TABLE IF NOT EXISTS）。

CREATE TABLE IF NOT EXISTS `pm_page_assets` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '配置ID',
  `asset_key` VARCHAR(64) NOT NULL COMMENT '页面资源键，小写字母/数字/短横线，如 home-banner、share-mine',
  `media_file_id` BIGINT NOT NULL COMMENT '媒体文件ID，引用 media_files.id',
  `url` VARCHAR(512) NOT NULL COMMENT '图片地址快照',
  `width` INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '图片宽，来自上传解析结果',
  `height` INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '图片高，来自上传解析结果',
  `title` VARCHAR(64) NOT NULL DEFAULT '' COMMENT '运营备注标题，可为空',
  `sort_order` INT NOT NULL DEFAULT 0 COMMENT '同 key 下的展示顺序，小的在前',
  `enabled` TINYINT(1) NOT NULL DEFAULT 1 COMMENT '是否启用',
  `remark` VARCHAR(200) NOT NULL DEFAULT '' COMMENT '配置说明',
  `created_by` BIGINT DEFAULT NULL COMMENT '创建人用户ID',
  `updated_by` BIGINT DEFAULT NULL COMMENT '最后修改人用户ID',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_page_assets_key_file` (`asset_key`, `media_file_id`),
  KEY `idx_page_assets_key` (`asset_key`, `enabled`, `sort_order`),
  CONSTRAINT `ck_page_assets_key`
    CHECK (`asset_key` REGEXP '^[a-z0-9][a-z0-9-]{0,63}$'),
  CONSTRAINT `ck_page_assets_media` CHECK (`media_file_id` > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='页面图片配置（分享图、Banner 等按 key 取图）';
