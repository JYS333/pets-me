-- Pets Me 省市区行政区划（pm_region，2026-11-19）
--
-- 用途：
--   1. 小程序省市区选择器（GET /api/v1/regions/tree 三级结构，含编码与名称）；
--   2. 把 IP 解析出的省份映射成稳定的 province_id / province_name，随帖子等内容落库。
--
-- 数据来源（随仓库快照，生成脚本 tools/region/build_region_sql.py）：
--   * china-division@2.7.0/dist/pca-code.json（31 省级 + 地级 + 县级，GB/T 2260 编码）
--     上游：https://github.com/modood/Administrative-divisions-of-China
--   * china-division@2.7.0/dist/HK-MO-TW.json（港澳台三级结构，上游无编码）
--
-- 编码规则（code 列）：
--   省级 6 位（110000）、地级 6 位（110100）、县级 6 位（110101），均为 GB/T 2260 代码。
--   港澳台按国标前两位补扩展码：台湾 71xxxx、香港 81xxxx、澳门 82xxxx（非官方下发代码）。
--   直筒子市（东莞 4419、中山 4420、儋州 4604、嘉峪关 6202）第三级为街道/镇，编码 9 位。
--
-- id 规则：
--   省级 1..34 按国标顺序，地级从 1001 起，县级从 10001 起，由生成脚本固定。
--   小程序与管理端一律以 id 关联；code 只用于展示与外部系统对齐。
--   直辖市只有一个地级节点（如「上海市」），重庆的「市辖区 / 县」合并为一个「重庆市」节点。
--
-- 幂等：
--   以主键 id 做 UPSERT，可重复执行；enabled 不在更新列内，管理端停用的区域重跑种子不会被改回启用。
--   下线区域请改 enabled=0，不要删除行，否则历史内容的 province_id 会指向不存在的记录（数据库不建外键）。
--
-- 执行顺序（全新库）：
--   1. sql/pets-me-front-auth.sql
--   2. sql/pets-me-community.sql
--   3. sql/pets-me-community-mbti.sql
--   4. sql/pets-me-community-mbti-data.sql
--   5. sql/pets-me-community-pet-categories.sql
--   6. sql/pets-me-region.sql                     本文件
--   7. sql/pets-me-community-dicts.sql
--   8. sql/pets-me-community-menus.sql
--   9. sql/pets-me-community-jobs.sql

SET NAMES utf8mb4;

-- ---------------------------------------------------------------------------
-- 0. 省市区行政区划表
-- ---------------------------------------------------------------------------

CREATE TABLE IF NOT EXISTS `pm_region` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '区域ID，种子显式固定；内容表以它关联',
  `parent_id` BIGINT NOT NULL DEFAULT 0 COMMENT '父级区域ID，省级为 0',
  `level` TINYINT NOT NULL COMMENT '层级：1省 2市 3区县',
  `code` VARCHAR(12) NOT NULL COMMENT '行政区划代码，GB/T 2260；港澳台为扩展码',
  `name` VARCHAR(64) NOT NULL COMMENT '区域名称',
  `sort_order` INT NOT NULL DEFAULT 0 COMMENT '同级排序，从 1 开始',
  `enabled` TINYINT(1) NOT NULL DEFAULT 1 COMMENT '是否启用：1启用 0停用',
  `created_by` BIGINT DEFAULT NULL COMMENT '创建人用户ID',
  `updated_by` BIGINT DEFAULT NULL COMMENT '最后修改人用户ID',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_pm_region_code` (`level`, `code`),
  KEY `idx_pm_region_parent` (`parent_id`, `level`, `sort_order`),
  KEY `idx_pm_region_name` (`name`),
  CONSTRAINT `ck_pm_region_level` CHECK (`level` BETWEEN 1 AND 3)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='省市区行政区划';

-- ---------------------------------------------------------------------------
-- 1. 已部署库补列：内容是「发布地省份」，由请求 IP 解析后落快照
--    （全新库已包含在 sql/pets-me-community.sql 的 posts 建表语句里，本段幂等跳过）
-- ---------------------------------------------------------------------------

SET @ddl := (
  SELECT IF(
    COUNT(*) = 0,
    'ALTER TABLE `posts` ADD COLUMN `province_id` BIGINT DEFAULT NULL COMMENT ''发布地省份ID（pm_region.id，按 IP 解析）'' AFTER `pet_id`, ADD COLUMN `province_name` VARCHAR(64) DEFAULT NULL COMMENT ''发布地省份名称快照'' AFTER `province_id`, ADD KEY `idx_posts_province` (`province_id`)',
    'DO 1'
  )
  FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'posts' AND COLUMN_NAME = 'province_id'
);
PREPARE region_ddl FROM @ddl;
EXECUTE region_ddl;
DEALLOCATE PREPARE region_ddl;

-- ---------------------------------------------------------------------------
-- 2. 种子数据
-- ---------------------------------------------------------------------------
