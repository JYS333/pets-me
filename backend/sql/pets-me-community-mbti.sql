-- Pets Me 性格测试（MBTI）表 —— schema v3.0，一期特性
--
-- 本脚本是一期必执行脚本，顺序在 sql/pets-me-community.sql 之后；
-- 内容种子在 sql/pets-me-community-mbti-data.sql，两脚本必须成对执行。
--
-- 能力边界（仍待产品细化，但不阻塞建表）：
--   * 仅支持一级分类 cat/dog；
--   * 结果由前端计算并提交完整快照，后端只做结构与版本校验（开发方案 §5.8）；
--   * 16 型文案以 mbti_types 为唯一事实源，宠物列表/详情通过
--     pets.mbti_type_code + pets.mbti_bit_key 投影，不回落实时聚合。
--
-- 内容事实源：backend/docs/2026/宠物MBTI-题库与计分规则.md 与
--            backend/docs/2026/宠物MBTI-16型结果.md。
--
-- 依赖：pm_user（认证域）、pets、pm_pet_category（一级分类只能是 cat/dog）。
-- 执行顺序：第 3 步，在 sql/pets-me-community.sql 之后。

SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS `mbti_questions` (
  `id` VARCHAR(64) NOT NULL COMMENT '题目ID，例如 EC1、DA3',
  `species` VARCHAR(16) NOT NULL COMMENT '适用物种：cat|dog',
  `dimension` CHAR(1) NOT NULL COMMENT '维度：E 精力、A 依恋、B 胆量、N 情绪',
  `question` VARCHAR(200) NOT NULL COMMENT '题干',
  `options` JSON NOT NULL COMMENT '选项数组，固定两项：[{key:a|b, pole:high|low, text}]',
  `is_tiebreaker` TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否平局决胜题：0 否、1 是',
  `enabled` TINYINT(1) NOT NULL DEFAULT 1 COMMENT '是否启用：0 否、1 是',
  `version` VARCHAR(16) NOT NULL DEFAULT 'v1' COMMENT '题库版本，结果记录同一版本',
  `sort_order` INT NOT NULL DEFAULT 0 COMMENT '出题顺序',
  `created_by` BIGINT DEFAULT NULL COMMENT '创建人用户ID',
  `updated_by` BIGINT DEFAULT NULL COMMENT '最后修改人用户ID',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_mbti_questions_pick` (`species`, `version`, `enabled`, `sort_order`),
  KEY `idx_mbti_questions_dimension` (`version`, `dimension`, `is_tiebreaker`),
  CONSTRAINT `ck_mbti_questions_species` CHECK (`species` IN ('cat', 'dog')),
  CONSTRAINT `ck_mbti_questions_dimension`
    CHECK (`dimension` IN ('E', 'A', 'B', 'N'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='宠物性格测试题库';

CREATE TABLE IF NOT EXISTS `mbti_types` (
  `bit_key` CHAR(4) NOT NULL COMMENT '四位类型位，维度顺序 E/A/B/N，1=活跃/粘人/胆大/敏感',
  `type_code` VARCHAR(16) NOT NULL COMMENT '类型英文词，例如 GOGO',
  `type_name` VARCHAR(64) NOT NULL COMMENT '类型中文名，例如 永动小马达',
  `portrait` VARCHAR(200) NOT NULL COMMENT '一句话画像',
  `tags` JSON NOT NULL COMMENT '性格标签字符串数组，1-3 项',
  `advice` VARCHAR(200) NOT NULL DEFAULT '' COMMENT '相处建议',
  `version` VARCHAR(16) NOT NULL DEFAULT 'v1' COMMENT '类型文案版本，随题库版本同步升级',
  `enabled` TINYINT(1) NOT NULL DEFAULT 1 COMMENT '是否启用：0 否、1 是',
  `sort_order` INT NOT NULL DEFAULT 0 COMMENT '展示顺序',
  `created_by` BIGINT DEFAULT NULL COMMENT '创建人用户ID',
  `updated_by` BIGINT DEFAULT NULL COMMENT '最后修改人用户ID',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (`bit_key`),
  UNIQUE KEY `uk_mbti_types_code` (`type_code`),
  KEY `idx_mbti_types_enabled` (`enabled`, `sort_order`, `bit_key`),
  CONSTRAINT `ck_mbti_types_bit_key` CHECK (`bit_key` REGEXP '^[01]{4}$')
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='宠物性格测试 16 型文案';

CREATE TABLE IF NOT EXISTS `pet_mbti_results` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '结果记录ID',
  `pet_id` BIGINT NOT NULL COMMENT '宠物ID',
  `user_id` BIGINT NOT NULL COMMENT '测试发起用户ID（宠物主人）',
  `category_id` VARCHAR(64) NOT NULL COMMENT '测试时宠物二级分类ID快照',
  `bit_key` CHAR(4) NOT NULL COMMENT '四位类型位，例如 1110',
  `type_code` VARCHAR(16) NOT NULL COMMENT '类型词，例如 GOGO',
  `type_name` VARCHAR(64) NOT NULL COMMENT '类型名称，例如 永动小马达',
  `test_version` VARCHAR(16) NOT NULL DEFAULT 'v1' COMMENT '题库版本',
  `result_json` JSON NOT NULL COMMENT '完整结果快照：scores/percentages/dimensions/tieBreaks/questionSnapshot/answers',
  `created_by` BIGINT DEFAULT NULL COMMENT '创建人用户ID',
  `updated_by` BIGINT DEFAULT NULL COMMENT '最后修改人用户ID',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '测试时间',
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_pet_mbti_results_pet` (`pet_id`, `created_at` DESC, `id` DESC),
  KEY `idx_pet_mbti_results_user` (`user_id`, `created_at` DESC),
  KEY `idx_pet_mbti_results_type` (`type_code`),
  CONSTRAINT `ck_pet_mbti_results_bit_key` CHECK (`bit_key` REGEXP '^[01]{4}$')
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='宠物性格测试结果';
