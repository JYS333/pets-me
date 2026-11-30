-- Pets Me 宠物社区业务表（schema v3.0，2026-11-17）
--
-- 设计边界：
--   * 本项目按全新库设计，不提供历史库迁移或兼容字段。
--   * PRD 与根目录接口契约是目标事实源；旧大事年表、species/breed 历史列不再保留。
--   * 时间线采用事件主表 + 照片子表，支持标题、正文、发生时间和最多 3 张照片。
--   * 宠物使用 admin_user_id 标识唯一主管理员，普通成员落在 pet_care_members。
--   * 时间线使用 pets.timeline_public 总开关 + 节点 visibility 双层控制。
--   * 宠物列表顺序由 pets.sort_order 持久化，每个用户固定 0~2 三个槽位。
--   * 所有业务表包含 created_by/updated_by，系统自动操作允许为空。
--   * 数据库不建外键，归属、计数、级联和媒体引用由 Service 事务保证。
--
-- 全新库执行顺序：
--   1. sql/pets-me-front-auth.sql              小程序登录与手机号
--   2. sql/pets-me-community.sql               本文件
--   3. sql/pets-me-community-mbti.sql          MBTI 题库、类型与结果建表
--   4. sql/pets-me-community-mbti-data.sql     MBTI 题库与 16 型内容种子
--   5. sql/pets-me-community-pet-categories.sql 宠物一二级分类种子
--   6. sql/pets-me-region.sql                  省市区行政区划 + 帖子发布地补列
--   7. sql/pets-me-community-dicts.sql         后台字典
--   8. sql/pets-me-community-menus.sql         后台菜单
--   9. sql/pets-me-community-jobs.sql          定时任务

SET NAMES utf8mb4;

-- ---------------------------------------------------------------------------
-- 1. 用户资料与关注
-- ---------------------------------------------------------------------------

CREATE TABLE IF NOT EXISTS `pm_user_profile` (
  `user_id` BIGINT NOT NULL COMMENT 'pm_user.id，认证域主键',
  `public_user_no` VARCHAR(32) NOT NULL COMMENT '公开用户号，用于精确/前缀搜索',
  `nickname` VARCHAR(20) NOT NULL DEFAULT 'pets-me新用户' COMMENT '社区昵称，1-20 字',
  `avatar_url` VARCHAR(512) NOT NULL DEFAULT '' COMMENT '社区头像地址，空串表示无头像',
  `bio` VARCHAR(60) NOT NULL DEFAULT '' COMMENT '个人简介，最多 60 字',
  `gender` TINYINT NOT NULL DEFAULT 0 COMMENT '性别：0 不公开、1 男、2 女',
  `is_gender_visible` TINYINT(1) NOT NULL DEFAULT 0 COMMENT '性别是否公开',
  `birthday` DATE DEFAULT NULL COMMENT '生日，可空',
  `city` VARCHAR(32) NOT NULL DEFAULT '' COMMENT '城市，注册时选填，最多 32 字',
  `registered_at` DATETIME(3) DEFAULT NULL COMMENT '完成手机号注册的时间，空表示未注册',
  `post_count` INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '已发布帖子数',
  `like_count` INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '帖子累计获赞数',
  `created_vote_count` INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '发起的投票数',
  `pet_count` TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '宠物数，上限 3',
  `follower_count` INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '粉丝数',
  `following_count` INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '关注数',
  `created_by` BIGINT DEFAULT NULL COMMENT '创建人用户ID；系统自动创建时为空',
  `updated_by` BIGINT DEFAULT NULL COMMENT '最后修改人用户ID；系统自动更新时为空',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (`user_id`),
  UNIQUE KEY `uk_pm_user_profile_public_user_no` (`public_user_no`),
  KEY `idx_pm_user_profile_nickname` (`nickname`),
  FULLTEXT KEY `ft_pm_user_profile_nickname` (`nickname`) WITH PARSER ngram,
  KEY `idx_pm_user_profile_created_at` (`created_at`),
  KEY `idx_pm_user_profile_registered_at` (`registered_at`, `user_id`),
  CONSTRAINT `ck_pm_user_profile_gender` CHECK (`gender` IN (0, 1, 2)),
  CONSTRAINT `ck_pm_user_profile_gender_visible`
    CHECK (`gender` <> 0 OR `is_gender_visible` = 0),
  CONSTRAINT `ck_pm_user_profile_pet_count` CHECK (`pet_count` <= 3)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='小程序用户社区资料';

CREATE TABLE IF NOT EXISTS `pm_user_follow` (
  `follower_id` BIGINT NOT NULL COMMENT '发起关注的用户ID',
  `followee_id` BIGINT NOT NULL COMMENT '被关注的用户ID',
  `created_by` BIGINT DEFAULT NULL COMMENT '创建人用户ID',
  `updated_by` BIGINT DEFAULT NULL COMMENT '最后修改人用户ID',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '关注时间',
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (`follower_id`, `followee_id`),
  KEY `idx_pm_user_follow_followee` (`followee_id`, `created_at` DESC, `follower_id`),
  KEY `idx_pm_user_follow_follower` (`follower_id`, `created_at` DESC, `followee_id`),
  CONSTRAINT `ck_pm_user_follow_self` CHECK (`follower_id` <> `followee_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户关注关系';

-- 用户可扩展设置（契约 v0.22 §5.4.1）：独立资源，后续偏好继续在本表加列。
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

-- ---------------------------------------------------------------------------
-- 2. 宠物分类树
-- ---------------------------------------------------------------------------

CREATE TABLE IF NOT EXISTS `pm_pet_category` (
  `id` VARCHAR(64) NOT NULL COMMENT '分类ID：一级 cat、二级 cat-1',
  `parent_id` VARCHAR(64) NOT NULL DEFAULT '' COMMENT '父分类ID，一级为空串',
  `level` TINYINT UNSIGNED NOT NULL COMMENT '层级：1 一级、2 二级',
  `code` VARCHAR(32) NOT NULL DEFAULT '' COMMENT '稳定业务标识，一级与 id 一致',
  `name` VARCHAR(64) NOT NULL COMMENT '展示名称',
  `aliases` JSON DEFAULT NULL COMMENT '搜索别名数组',
  `enabled` TINYINT(1) NOT NULL DEFAULT 1 COMMENT '是否启用',
  `sort_order` INT NOT NULL DEFAULT 0 COMMENT '同层展示顺序',
  `created_by` BIGINT DEFAULT NULL COMMENT '创建人用户ID',
  `updated_by` BIGINT DEFAULT NULL COMMENT '最后修改人用户ID',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_pm_pet_category_parent_name` (`parent_id`, `name`),
  KEY `idx_pm_pet_category_parent_sort` (`parent_id`, `sort_order`),
  KEY `idx_pm_pet_category_level_enabled` (`level`, `enabled`, `sort_order`),
  CONSTRAINT `ck_pm_pet_category_level` CHECK (`level` IN (1, 2)),
  CONSTRAINT `ck_pm_pet_category_parent`
    CHECK ((`level` = 1 AND `parent_id` = '') OR (`level` = 2 AND `parent_id` <> ''))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='宠物一二级分类树';

-- ---------------------------------------------------------------------------
-- 3. 宠物档案、照片与照片墙
-- ---------------------------------------------------------------------------

CREATE TABLE IF NOT EXISTS `pets` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '宠物ID',
  `admin_user_id` BIGINT NOT NULL COMMENT '唯一主管理员用户ID',
  `name` VARCHAR(30) NOT NULL COMMENT '宠物昵称，1-30 字',
  `category_l1_id` VARCHAR(64) NOT NULL COMMENT '一级分类ID快照，例如 cat/dog',
  `category_id` VARCHAR(64) NOT NULL COMMENT '二级分类ID，pm_pet_category.id',
  `category_name_snapshot` VARCHAR(64) NOT NULL COMMENT '二级分类名称快照',
  `gender` VARCHAR(16) NOT NULL DEFAULT 'unknown' COMMENT '性别：male|female|unknown',
  `birthday` DATE DEFAULT NULL COMMENT '生日',
  `home_date` DATE DEFAULT NULL COMMENT '到家日期',
  `neutered` TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否绝育',
  `neutered_visible` TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否公开绝育状态；默认否',
  `personality` JSON NOT NULL COMMENT '性格标签字符串数组，1-5 项',
  `intro` VARCHAR(120) NOT NULL DEFAULT '' COMMENT '宠物简介，最多 120 字',
  `avatar_file_id` BIGINT NOT NULL COMMENT '封面媒体文件ID',
  `avatar_url` VARCHAR(512) NOT NULL COMMENT '封面图片地址快照',
  `like_count` INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '累计获赞数',
  `visibility` VARCHAR(16) NOT NULL DEFAULT 'public' COMMENT '宠物主页可见性：public|private',
  `timeline_public` TINYINT(1) NOT NULL DEFAULT 0 COMMENT '时间线是否对外开放；默认否',
  `wall_public` TINYINT(1) NOT NULL DEFAULT 1 COMMENT '照片墙是否公开；默认是',
  `member_limit` TINYINT UNSIGNED NOT NULL DEFAULT 1 COMMENT '普通养护成员名额，不含主管理员',
  `status` VARCHAR(16) NOT NULL DEFAULT 'normal' COMMENT '状态：normal|disabled',
  `sort_order` TINYINT UNSIGNED NOT NULL COMMENT '用户宠物列表顺序：0-2',
  `mbti_type_code` VARCHAR(16) DEFAULT NULL COMMENT '最新 MBTI 类型词，对应 mbti_types.type_code',
  `mbti_bit_key` CHAR(4) DEFAULT NULL COMMENT '最新 MBTI 四位类型位，对应 mbti_types.bit_key',
  `mbti_tested_at` DATETIME(3) DEFAULT NULL COMMENT '最近 MBTI 测试时间',
  `created_by` BIGINT DEFAULT NULL COMMENT '创建人用户ID',
  `updated_by` BIGINT DEFAULT NULL COMMENT '最后修改人用户ID',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_pets_admin_sort` (`admin_user_id`, `sort_order`),
  KEY `idx_pets_admin_status` (`admin_user_id`, `status`, `sort_order`),
  KEY `idx_pets_public` (`visibility`, `status`, `created_at`),
  KEY `idx_pets_category` (`category_l1_id`, `category_id`),
  KEY `idx_pets_rank` (`category_l1_id`, `status`, `like_count` DESC),
  CONSTRAINT `ck_pets_gender` CHECK (`gender` IN ('male', 'female', 'unknown')),
  CONSTRAINT `ck_pets_visibility` CHECK (`visibility` IN ('public', 'private')),
  CONSTRAINT `ck_pets_status` CHECK (`status` IN ('normal', 'disabled')),
  CONSTRAINT `ck_pets_sort_order` CHECK (`sort_order` <= 2),
  CONSTRAINT `ck_pets_member_limit` CHECK (`member_limit` BETWEEN 1 AND 2),
  CONSTRAINT `ck_pets_mbti_bit_key`
    CHECK (`mbti_bit_key` IS NULL OR `mbti_bit_key` REGEXP '^[01]{4}$'),
  CONSTRAINT `ck_pets_mbti_projection`
    CHECK ((`mbti_type_code` IS NULL AND `mbti_bit_key` IS NULL)
        OR (`mbti_type_code` IS NOT NULL AND `mbti_bit_key` IS NOT NULL))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='宠物档案';

CREATE TABLE IF NOT EXISTS `pet_care_members` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '共同养护关系ID',
  `pet_id` BIGINT NOT NULL COMMENT '宠物ID',
  `user_id` BIGINT NOT NULL COMMENT '普通养护成员用户ID',
  `slot_no` TINYINT UNSIGNED NOT NULL COMMENT '成员名额槽位：1-2',
  `bound_by` BIGINT NOT NULL COMMENT '发起绑定的主管理员用户ID',
  `joined_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '绑定生效时间',
  `created_by` BIGINT DEFAULT NULL COMMENT '创建人用户ID',
  `updated_by` BIGINT DEFAULT NULL COMMENT '最后修改人用户ID',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_pet_care_members_user` (`pet_id`, `user_id`),
  UNIQUE KEY `uk_pet_care_members_slot` (`pet_id`, `slot_no`),
  KEY `idx_pet_care_members_user_joined` (`user_id`, `joined_at` DESC),
  KEY `idx_pet_care_members_bound_by` (`bound_by`, `joined_at`),
  CONSTRAINT `ck_pet_care_members_slot` CHECK (`slot_no` BETWEEN 1 AND 2)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='宠物当前有效共同养护成员';

CREATE TABLE IF NOT EXISTS `pet_care_member_logs` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '共同养护操作日志ID',
  `relation_id` BIGINT NOT NULL COMMENT 'pet_care_members.id',
  `pet_id` BIGINT NOT NULL COMMENT '宠物ID',
  `user_id` BIGINT NOT NULL COMMENT '成员用户ID',
  `action` VARCHAR(16) NOT NULL COMMENT '操作：bound|removed|left',
  `operator_id` BIGINT NOT NULL COMMENT '实际操作用户ID',
  `created_by` BIGINT DEFAULT NULL COMMENT '创建人用户ID',
  `updated_by` BIGINT DEFAULT NULL COMMENT '最后修改人用户ID',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '发生时间',
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_pet_care_member_logs_pet` (`pet_id`, `created_at` DESC, `id` DESC),
  KEY `idx_pet_care_member_logs_user` (`user_id`, `created_at` DESC),
  KEY `idx_pet_care_member_logs_relation` (`relation_id`),
  CONSTRAINT `ck_pet_care_member_logs_action`
    CHECK (`action` IN ('bound', 'removed', 'left'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='共同养护绑定、移除和退出日志';

CREATE TABLE IF NOT EXISTS `pet_photos` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '宠物照片ID',
  `pet_id` BIGINT NOT NULL COMMENT '宠物ID',
  `media_file_id` BIGINT NOT NULL COMMENT '媒体文件ID',
  `url` VARCHAR(512) NOT NULL COMMENT '图片访问地址快照',
  `width` INT UNSIGNED NOT NULL COMMENT '像素宽度',
  `height` INT UNSIGNED NOT NULL COMMENT '像素高度',
  `sort_order` TINYINT UNSIGNED NOT NULL COMMENT '展示顺序，0-8',
  `created_by` BIGINT DEFAULT NULL COMMENT '创建人用户ID',
  `updated_by` BIGINT DEFAULT NULL COMMENT '最后修改人用户ID',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_pet_photos_order` (`pet_id`, `sort_order`),
  UNIQUE KEY `uk_pet_photos_media` (`pet_id`, `media_file_id`),
  KEY `idx_pet_photos_media` (`media_file_id`),
  CONSTRAINT `ck_pet_photos_order` CHECK (`sort_order` <= 8)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='宠物照片';

CREATE TABLE IF NOT EXISTS `pet_photo_walls` (
  `pet_id` BIGINT NOT NULL COMMENT '宠物ID，一宠一墙',
  `layout_id` VARCHAR(32) NOT NULL COMMENT '模板ID，例如 4-a、9-b',
  `mode` VARCHAR(16) NOT NULL COMMENT '模式：multi|single',
  `photo_ids` JSON NOT NULL COMMENT 'pet_photos.id 数组，按模板窗口顺序',
  `single_photo_id` BIGINT DEFAULT NULL COMMENT '单图切割模式使用的 pet_photos.id',
  `gap` TINYINT UNSIGNED NOT NULL DEFAULT 3 COMMENT '图片间距，固定为 3',
  `created_by` BIGINT DEFAULT NULL COMMENT '创建人用户ID',
  `updated_by` BIGINT DEFAULT NULL COMMENT '最后修改人用户ID',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (`pet_id`),
  CONSTRAINT `ck_pet_photo_walls_mode` CHECK (`mode` IN ('multi', 'single')),
  CONSTRAINT `ck_pet_photo_walls_single_photo`
    CHECK (`mode` <> 'single' OR `single_photo_id` IS NOT NULL),
  CONSTRAINT `ck_pet_photo_walls_gap` CHECK (`gap` = 3)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='宠物照片墙';

-- ---------------------------------------------------------------------------
-- 4. 健康记录与时间线
-- ---------------------------------------------------------------------------

CREATE TABLE IF NOT EXISTS `pet_care_records` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '健康记录ID',
  `pet_id` BIGINT NOT NULL COMMENT '宠物ID',
  `type` VARCHAR(16) NOT NULL COMMENT '类型：vaccine|deworm|neuter|checkup|visit|grooming|medication|other-treatment',
  `title` VARCHAR(64) NOT NULL COMMENT '记录名称',
  `product_name` VARCHAR(128) NOT NULL DEFAULT '' COMMENT '产品名称，空串表示未填写',
  `happened_at` DATE NOT NULL COMMENT '发生日期',
  `next_due_at` DATE DEFAULT NULL COMMENT '下次到期日期',
  `created_by` BIGINT NOT NULL COMMENT '操作用户ID',
  `updated_by` BIGINT DEFAULT NULL COMMENT '最后修改人用户ID',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_pet_care_pet_happened` (`pet_id`, `happened_at`),
  KEY `idx_pet_care_pet_due` (`pet_id`, `next_due_at`),
  KEY `idx_pet_care_due_type` (`next_due_at`, `type`),
  CONSTRAINT `ck_pet_care_type` CHECK (
    `type` IN (
      'vaccine', 'deworm', 'neuter', 'checkup',
      'visit', 'grooming', 'medication', 'other-treatment'
    )
  ),
  CONSTRAINT `ck_pet_care_due_date`
    CHECK (`next_due_at` IS NULL OR `next_due_at` >= `happened_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='宠物健康记录';

CREATE TABLE IF NOT EXISTS `pet_timeline_events` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '时间线事件ID',
  `pet_id` BIGINT NOT NULL COMMENT '宠物ID',
  `title` VARCHAR(100) NOT NULL COMMENT '事件标题，1-100 字',
  `body` VARCHAR(1000) NOT NULL DEFAULT '' COMMENT '事件正文，最多 1000 字',
  `occurred_at` DATETIME(3) NOT NULL COMMENT '发生时间',
  `visibility` VARCHAR(16) NOT NULL DEFAULT 'private' COMMENT '单条可见性：public|private',
  `origin` VARCHAR(16) NOT NULL DEFAULT 'manual' COMMENT '来源：manual|care',
  `care_type` VARCHAR(16) DEFAULT NULL COMMENT '照顾记录自动生成时的健康记录类型',
  `source_care_record_id` BIGINT DEFAULT NULL COMMENT '来源 pet_care_records.id',
  `spacetime_group_id` VARCHAR(64) DEFAULT NULL COMMENT '错位时空组ID：同一宠物下的手写记录共享同一值，未分组为 NULL',
  `created_by` BIGINT NOT NULL COMMENT '原作者用户ID',
  `updated_by` BIGINT NOT NULL COMMENT '最后修改人用户ID',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_pet_timeline_care_source` (`source_care_record_id`),
  KEY `idx_pet_timeline_order` (`pet_id`, `occurred_at` DESC, `id` DESC),
  KEY `idx_pet_timeline_visible` (`pet_id`, `visibility`, `occurred_at` DESC),
  KEY `idx_pet_timeline_spacetime` (`pet_id`, `spacetime_group_id`),
  CONSTRAINT `ck_pet_timeline_visibility` CHECK (`visibility` IN ('public', 'private')),
  CONSTRAINT `ck_pet_timeline_origin` CHECK (`origin` IN ('manual', 'care')),
  CONSTRAINT `ck_pet_timeline_spacetime_manual`
    CHECK (`spacetime_group_id` IS NULL OR `origin` = 'manual'),
  CONSTRAINT `ck_pet_timeline_source` CHECK (
    (`origin` = 'manual' AND `care_type` IS NULL AND `source_care_record_id` IS NULL)
    OR
    (`origin` = 'care' AND `care_type` IN (
      'vaccine', 'deworm', 'neuter', 'checkup',
      'visit', 'grooming', 'medication', 'other-treatment'
    ) AND `source_care_record_id` IS NOT NULL)
  )
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='宠物时间线事件';

CREATE TABLE IF NOT EXISTS `pet_timeline_photos` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '时间线照片ID',
  `timeline_event_id` BIGINT NOT NULL COMMENT 'pet_timeline_events.id',
  `media_file_id` BIGINT NOT NULL COMMENT '媒体文件ID',
  `url` VARCHAR(512) NOT NULL COMMENT '图片地址快照',
  `width` INT UNSIGNED NOT NULL COMMENT '像素宽度',
  `height` INT UNSIGNED NOT NULL COMMENT '像素高度',
  `sort_order` TINYINT UNSIGNED NOT NULL COMMENT '展示顺序，0-2',
  `created_by` BIGINT DEFAULT NULL COMMENT '创建人用户ID',
  `updated_by` BIGINT DEFAULT NULL COMMENT '最后修改人用户ID',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_pet_timeline_photos_order` (`timeline_event_id`, `sort_order`),
  UNIQUE KEY `uk_pet_timeline_photos_media` (`timeline_event_id`, `media_file_id`),
  KEY `idx_pet_timeline_photos_media` (`media_file_id`),
  CONSTRAINT `ck_pet_timeline_photos_order` CHECK (`sort_order` <= 2)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='宠物时间线照片，单个事件最多 3 张';

-- ---------------------------------------------------------------------------
-- 5. 宠物人气与榜单
-- ---------------------------------------------------------------------------

CREATE TABLE IF NOT EXISTS `pet_likes` (
  `pet_id` BIGINT NOT NULL COMMENT '宠物ID',
  `user_id` BIGINT NOT NULL COMMENT '点赞用户ID',
  `created_by` BIGINT DEFAULT NULL COMMENT '创建人用户ID',
  `updated_by` BIGINT DEFAULT NULL COMMENT '最后修改人用户ID',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '点赞时间',
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (`pet_id`, `user_id`),
  KEY `idx_pet_likes_user_created` (`user_id`, `created_at` DESC),
  KEY `idx_pet_likes_pet_created` (`pet_id`, `created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='宠物点赞关系';

CREATE TABLE IF NOT EXISTS `pet_weekly_stats` (
  `pet_id` BIGINT NOT NULL COMMENT '宠物ID',
  `week_start` DATE NOT NULL COMMENT '自然周起始日，周一',
  `like_count` INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '该周获赞数',
  `created_by` BIGINT DEFAULT NULL COMMENT '创建人用户ID',
  `updated_by` BIGINT DEFAULT NULL COMMENT '最后修改人用户ID',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (`pet_id`, `week_start`),
  KEY `idx_pet_weekly_rank` (`week_start`, `like_count` DESC, `pet_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='宠物按周获赞统计';

CREATE TABLE IF NOT EXISTS `pet_ranking_periods` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '榜单周期ID',
  `period_type` VARCHAR(8) NOT NULL COMMENT '周期类型：week|month',
  `period_start` DATE NOT NULL COMMENT '统计开始日期，含',
  `period_end` DATE NOT NULL COMMENT '统计结束日期，含',
  `category_l1_id` VARCHAR(64) NOT NULL DEFAULT 'all' COMMENT '一级分类ID，all 表示全站榜',
  `category_l1_name_snapshot` VARCHAR(64) NOT NULL DEFAULT '全部' COMMENT '一级分类名称快照',
  `status` VARCHAR(16) NOT NULL DEFAULT 'draft' COMMENT '状态：draft|published',
  `published_at` DATETIME(3) DEFAULT NULL COMMENT '正式发布时间',
  `created_by` BIGINT DEFAULT NULL COMMENT '创建人用户ID',
  `updated_by` BIGINT DEFAULT NULL COMMENT '最后修改人用户ID',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_pet_ranking_period` (`period_type`, `period_start`, `category_l1_id`),
  KEY `idx_pet_ranking_period_published` (`status`, `published_at`),
  CONSTRAINT `ck_pet_ranking_period_type` CHECK (`period_type` IN ('week', 'month')),
  CONSTRAINT `ck_pet_ranking_period_status` CHECK (`status` IN ('draft', 'published')),
  CONSTRAINT `ck_pet_ranking_period_range` CHECK (`period_end` >= `period_start`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='宠物榜单周期';

CREATE TABLE IF NOT EXISTS `pet_ranking_snapshots` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '榜单条目ID',
  `period_id` BIGINT NOT NULL COMMENT 'pet_ranking_periods.id',
  `rank_no` SMALLINT UNSIGNED NOT NULL COMMENT '名次，同分并列',
  `pet_id` BIGINT NOT NULL COMMENT '宠物ID',
  `owner_id` BIGINT NOT NULL COMMENT '主人用户ID',
  `name_snapshot` VARCHAR(30) NOT NULL COMMENT '宠物名快照',
  `category_id` VARCHAR(64) NOT NULL COMMENT '二级分类ID快照',
  `category_name_snapshot` VARCHAR(64) NOT NULL COMMENT '二级分类名称快照',
  `category_l1_id` VARCHAR(64) NOT NULL COMMENT '一级分类ID快照',
  `category_l1_name_snapshot` VARCHAR(64) NOT NULL COMMENT '一级分类名称快照',
  `photo_url` VARCHAR(512) NOT NULL DEFAULT '' COMMENT '榜单头像快照',
  `like_count` INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '本周期获赞数快照',
  `created_by` BIGINT DEFAULT NULL COMMENT '创建人用户ID',
  `updated_by` BIGINT DEFAULT NULL COMMENT '最后修改人用户ID',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_pet_ranking_snapshot_rank` (`period_id`, `rank_no`, `pet_id`),
  UNIQUE KEY `uk_pet_ranking_snapshot_pet` (`period_id`, `pet_id`),
  KEY `idx_pet_ranking_snapshot_pet` (`pet_id`),
  CONSTRAINT `ck_pet_ranking_snapshot_rank` CHECK (`rank_no` >= 1)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='宠物榜单已发布快照';

-- ---------------------------------------------------------------------------
-- 6. 媒体文件
-- ---------------------------------------------------------------------------

CREATE TABLE IF NOT EXISTS `media_files` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '媒体ID，对外为 fileId',
  `owner_user_id` BIGINT NOT NULL COMMENT '上传用户ID',
  `storage_type` VARCHAR(16) NOT NULL DEFAULT 'local' COMMENT '存储类型：local|oss',
  `object_key` VARCHAR(255) NOT NULL COMMENT '服务端对象键',
  `url` VARCHAR(512) NOT NULL COMMENT '公开访问地址',
  `mime` VARCHAR(64) NOT NULL COMMENT 'MIME类型',
  `size` BIGINT UNSIGNED NOT NULL COMMENT '文件字节数',
  `width` INT UNSIGNED NOT NULL COMMENT '像素宽度',
  `height` INT UNSIGNED NOT NULL COMMENT '像素高度',
  `sha256` CHAR(64) DEFAULT NULL COMMENT '文件 SHA-256',
  `status` VARCHAR(16) NOT NULL DEFAULT 'temporary' COMMENT '状态：temporary|published|rejected',
  `created_by` BIGINT DEFAULT NULL COMMENT '创建人用户ID',
  `updated_by` BIGINT DEFAULT NULL COMMENT '最后修改人用户ID',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  `expires_at` DATETIME(3) DEFAULT NULL COMMENT '临时文件过期时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_media_files_object_key` (`object_key`),
  KEY `idx_media_files_owner_status` (`owner_user_id`, `status`, `created_at`),
  KEY `idx_media_files_expires` (`status`, `expires_at`),
  KEY `idx_media_files_sha256` (`sha256`),
  CONSTRAINT `ck_media_files_storage` CHECK (`storage_type` IN ('local', 'oss')),
  CONSTRAINT `ck_media_files_status`
    CHECK (`status` IN ('temporary', 'published', 'rejected'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='媒体文件';

-- ---------------------------------------------------------------------------
-- 7. 社区帖子
-- ---------------------------------------------------------------------------

CREATE TABLE IF NOT EXISTS `posts` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '帖子ID',
  `user_id` BIGINT NOT NULL COMMENT '作者用户ID',
  `card_type` VARCHAR(16) NOT NULL COMMENT '卡片类型：image|vote',
  `content` VARCHAR(1000) NOT NULL DEFAULT '' COMMENT '帖子正文，最多 1000 字',
  `cover_url` VARCHAR(512) DEFAULT NULL COMMENT 'Feed 封面地址',
  `image_width` INT UNSIGNED DEFAULT NULL COMMENT '封面宽度',
  `image_height` INT UNSIGNED DEFAULT NULL COMMENT '封面高度',
  `category_l1_id` VARCHAR(64) NOT NULL DEFAULT '' COMMENT '一级分类ID，空串表示未分类',
  `tags` JSON NOT NULL COMMENT '话题标签字符串数组',
  `pet_id` BIGINT DEFAULT NULL COMMENT '关联宠物ID',
  `province_id` BIGINT DEFAULT NULL COMMENT '发布地省份ID（pm_region.id，按请求 IP 解析）',
  `province_name` VARCHAR(64) DEFAULT NULL COMMENT '发布地省份名称快照',
  `review_status` VARCHAR(16) NOT NULL DEFAULT 'pending' COMMENT '审核状态：draft|pending|published|rejected',
  `like_count` INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '有效点赞数',
  `published_at` DATETIME(3) DEFAULT NULL COMMENT '首次审核通过时间',
  `created_by` BIGINT DEFAULT NULL COMMENT '创建人用户ID',
  `updated_by` BIGINT DEFAULT NULL COMMENT '最后修改人用户ID',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_posts_feed` (`review_status`, `published_at` DESC, `id` DESC),
  KEY `idx_posts_feed_hot` (`review_status`, `like_count` DESC, `published_at` DESC, `id` DESC),
  KEY `idx_posts_card` (`card_type`, `review_status`, `published_at` DESC),
  KEY `idx_posts_user_created` (`user_id`, `created_at` DESC, `id` DESC),
  KEY `idx_posts_pet` (`pet_id`),
  KEY `idx_posts_province` (`province_id`),
  KEY `idx_posts_category` (`category_l1_id`, `review_status`),
  FULLTEXT KEY `ft_posts_content` (`content`) WITH PARSER ngram,
  CONSTRAINT `ck_posts_card_type` CHECK (`card_type` IN ('image', 'vote')),
  CONSTRAINT `ck_posts_review_status`
    CHECK (`review_status` IN ('draft', 'pending', 'published', 'rejected'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='社区帖子';

CREATE TABLE IF NOT EXISTS `post_images` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '帖子图片ID',
  `post_id` BIGINT NOT NULL COMMENT '帖子ID',
  `media_file_id` BIGINT NOT NULL COMMENT '媒体文件ID',
  `image_url` VARCHAR(512) NOT NULL COMMENT '图片地址',
  `width` INT UNSIGNED NOT NULL COMMENT '像素宽度',
  `height` INT UNSIGNED NOT NULL COMMENT '像素高度',
  `sort_order` TINYINT UNSIGNED NOT NULL COMMENT '排序，0-8，0 为封面',
  `created_by` BIGINT DEFAULT NULL COMMENT '创建人用户ID',
  `updated_by` BIGINT DEFAULT NULL COMMENT '最后修改人用户ID',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_post_images_order` (`post_id`, `sort_order`),
  UNIQUE KEY `uk_post_images_media` (`post_id`, `media_file_id`),
  KEY `idx_post_images_media` (`media_file_id`),
  CONSTRAINT `ck_post_images_order` CHECK (`sort_order` <= 8)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='帖子图片';

CREATE TABLE IF NOT EXISTS `post_pets` (
  `post_id` BIGINT NOT NULL COMMENT '帖子ID',
  `pet_id` BIGINT NOT NULL COMMENT '关联宠物ID',
  `category_l1_id` VARCHAR(64) NOT NULL DEFAULT '' COMMENT '宠物一级分类快照，供按分类筛选',
  `sort_order` TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '展示顺序，0 为首个关联宠物',
  `created_by` BIGINT DEFAULT NULL COMMENT '创建人用户ID',
  `updated_by` BIGINT DEFAULT NULL COMMENT '最后修改人用户ID',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (`post_id`, `pet_id`),
  KEY `idx_post_pets_pet` (`pet_id`),
  KEY `idx_post_pets_category` (`category_l1_id`),
  CONSTRAINT `ck_post_pets_order` CHECK (`sort_order` <= 2)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='帖子关联宠物（最多 3 只）';

CREATE TABLE IF NOT EXISTS `post_likes` (
  `post_id` BIGINT NOT NULL COMMENT '帖子ID',
  `user_id` BIGINT NOT NULL COMMENT '点赞用户ID',
  `created_by` BIGINT DEFAULT NULL COMMENT '创建人用户ID',
  `updated_by` BIGINT DEFAULT NULL COMMENT '最后修改人用户ID',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '点赞时间',
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (`post_id`, `user_id`),
  KEY `idx_post_likes_user_created` (`user_id`, `created_at` DESC)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='帖子点赞关系';

CREATE TABLE IF NOT EXISTS `feed_dismissals` (
  `user_id` BIGINT NOT NULL COMMENT '用户ID',
  `post_id` BIGINT NOT NULL COMMENT '帖子ID，投票通过 post_id 映射',
  `created_by` BIGINT DEFAULT NULL COMMENT '创建人用户ID',
  `updated_by` BIGINT DEFAULT NULL COMMENT '最后修改人用户ID',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '叉掉时间',
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (`user_id`, `post_id`),
  KEY `idx_feed_dismissals_post` (`post_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='推荐流排除关系';

-- ---------------------------------------------------------------------------
-- 8. 投票
-- ---------------------------------------------------------------------------

CREATE TABLE IF NOT EXISTS `votes` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '投票ID',
  `post_id` BIGINT NOT NULL COMMENT '关联帖子ID，一对一',
  `question` VARCHAR(100) NOT NULL COMMENT '投票问题，最多 100 字',
  `status` VARCHAR(16) NOT NULL DEFAULT 'open' COMMENT '状态：open|closed|cancelled',
  `deadline_at` DATETIME(3) NOT NULL COMMENT '截止时间',
  `closed_at` DATETIME(3) DEFAULT NULL COMMENT '实际关闭时间',
  `total_votes` INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '总票数',
  `created_by` BIGINT DEFAULT NULL COMMENT '创建人用户ID',
  `updated_by` BIGINT DEFAULT NULL COMMENT '最后修改人用户ID',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_votes_post_id` (`post_id`),
  KEY `idx_votes_status_deadline` (`status`, `deadline_at`),
  CONSTRAINT `ck_votes_status` CHECK (`status` IN ('open', 'closed', 'cancelled'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='社区投票';

CREATE TABLE IF NOT EXISTS `vote_options` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '投票选项ID',
  `vote_id` BIGINT NOT NULL COMMENT '投票ID',
  `text` VARCHAR(30) NOT NULL COMMENT '选项文案，最多 30 字',
  `image_file_id` BIGINT DEFAULT NULL COMMENT '选项配图媒体ID，可空',
  `image_url` VARCHAR(512) DEFAULT NULL COMMENT '选项配图地址',
  `image_width` INT UNSIGNED DEFAULT NULL COMMENT '配图宽度',
  `image_height` INT UNSIGNED DEFAULT NULL COMMENT '配图高度',
  `vote_count` INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '选项票数',
  `sort_order` TINYINT UNSIGNED NOT NULL COMMENT '排序，0-3',
  `created_by` BIGINT DEFAULT NULL COMMENT '创建人用户ID',
  `updated_by` BIGINT DEFAULT NULL COMMENT '最后修改人用户ID',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_vote_options_order` (`vote_id`, `sort_order`),
  KEY `idx_vote_options_image` (`image_file_id`),
  CONSTRAINT `ck_vote_options_order` CHECK (`sort_order` <= 3),
  CONSTRAINT `ck_vote_options_image` CHECK (
    (`image_file_id` IS NULL AND `image_url` IS NULL AND `image_width` IS NULL AND `image_height` IS NULL)
    OR
    (`image_file_id` IS NOT NULL AND `image_url` IS NOT NULL AND `image_width` IS NOT NULL AND `image_height` IS NOT NULL)
  )
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='投票选项';

CREATE TABLE IF NOT EXISTS `vote_images` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '投票补充图片ID',
  `vote_id` BIGINT NOT NULL COMMENT '投票ID',
  `media_file_id` BIGINT NOT NULL COMMENT '媒体文件ID',
  `url` VARCHAR(512) NOT NULL COMMENT '图片地址快照',
  `width` INT UNSIGNED NOT NULL COMMENT '像素宽度',
  `height` INT UNSIGNED NOT NULL COMMENT '像素高度',
  `sort_order` TINYINT UNSIGNED NOT NULL COMMENT '排序，0-2',
  `created_by` BIGINT DEFAULT NULL COMMENT '创建人用户ID',
  `updated_by` BIGINT DEFAULT NULL COMMENT '最后修改人用户ID',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_vote_images_order` (`vote_id`, `sort_order`),
  UNIQUE KEY `uk_vote_images_media` (`vote_id`, `media_file_id`),
  KEY `idx_vote_images_media` (`media_file_id`),
  CONSTRAINT `ck_vote_images_order` CHECK (`sort_order` <= 2)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='投票补充图片，最多 3 张';

CREATE TABLE IF NOT EXISTS `vote_ballots` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '选票ID',
  `vote_id` BIGINT NOT NULL COMMENT '投票ID',
  `user_id` BIGINT NOT NULL COMMENT '投票用户ID',
  `option_id` BIGINT NOT NULL COMMENT '投票选项ID',
  `reason` VARCHAR(200) DEFAULT NULL COMMENT '投票理由，可空；NULL 与空串等价',
  `created_by` BIGINT DEFAULT NULL COMMENT '创建人用户ID',
  `updated_by` BIGINT DEFAULT NULL COMMENT '最后修改人用户ID',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '提交时间',
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_vote_ballots_user` (`vote_id`, `user_id`),
  KEY `idx_vote_ballots_reason_page` (`vote_id`, `created_at` DESC, `id` DESC),
  KEY `idx_vote_ballots_user` (`user_id`, `created_at` DESC),
  KEY `idx_vote_ballots_option` (`option_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='投票选票与理由';

-- ---------------------------------------------------------------------------
-- 9. 消息、审核与举报
-- ---------------------------------------------------------------------------

CREATE TABLE IF NOT EXISTS `messages` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '消息ID',
  `user_id` BIGINT NOT NULL COMMENT '接收用户ID',
  `message_type` VARCHAR(16) NOT NULL COMMENT '类型：interaction|service|system',
  `title` VARCHAR(100) NOT NULL COMMENT '标题',
  `body` VARCHAR(500) NOT NULL COMMENT '正文',
  `payload` JSON DEFAULT NULL COMMENT '类型化业务载荷',
  `target_type` VARCHAR(16) NOT NULL DEFAULT 'none' COMMENT '跳转目标：post|vote|post_review|vote_review|pet|user|none',
  `target_id` BIGINT DEFAULT NULL COMMENT '跳转目标ID',
  `dedupe_key` VARCHAR(128) DEFAULT NULL COMMENT '通知幂等键',
  `is_read` TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否已读',
  `read_at` DATETIME(3) DEFAULT NULL COMMENT '已读时间',
  `created_by` BIGINT DEFAULT NULL COMMENT '创建人用户ID；系统消息为空',
  `updated_by` BIGINT DEFAULT NULL COMMENT '最后修改人用户ID；系统更新时为空',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_messages_dedupe` (`dedupe_key`),
  KEY `idx_messages_user_page` (`user_id`, `created_at` DESC, `id` DESC),
  KEY `idx_messages_user_type_read` (`user_id`, `message_type`, `is_read`),
  KEY `idx_messages_target` (`target_type`, `target_id`),
  CONSTRAINT `ck_messages_type`
    CHECK (`message_type` IN ('interaction', 'service', 'system')),
  CONSTRAINT `ck_messages_target_type`
    CHECK (`target_type` IN ('post', 'vote', 'post_review', 'vote_review', 'pet', 'user', 'none'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='站内消息';

CREATE TABLE IF NOT EXISTS `audit_tasks` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '审核任务ID',
  `target_type` VARCHAR(16) NOT NULL COMMENT '目标类型：post|vote|image|profile',
  `target_id` BIGINT NOT NULL COMMENT '目标业务ID',
  `source` VARCHAR(16) NOT NULL DEFAULT 'publish' COMMENT '来源：publish|report|spot_check',
  `machine_status` VARCHAR(16) NOT NULL DEFAULT 'pending' COMMENT '机审状态：pending|passed|rejected|error',
  `human_status` VARCHAR(16) NOT NULL DEFAULT 'pending' COMMENT '人工状态：pending|approved|rejected',
  `reject_reason` VARCHAR(500) DEFAULT NULL COMMENT '驳回或下架原因',
  `provider_trace_id` VARCHAR(128) DEFAULT NULL COMMENT '外部审核任务标识',
  `parent_audit_id` BIGINT DEFAULT NULL COMMENT '图片子任务所属内容审核主任务',
  `operator_id` BIGINT DEFAULT NULL COMMENT '管理端操作人ID',
  `report_id` BIGINT DEFAULT NULL COMMENT '来源举报ID',
  `created_by` BIGINT DEFAULT NULL COMMENT '创建人用户ID',
  `updated_by` BIGINT DEFAULT NULL COMMENT '最后修改人用户ID',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  `finished_at` DATETIME(3) DEFAULT NULL COMMENT '完成时间',
  PRIMARY KEY (`id`),
  KEY `idx_audit_machine_status` (`machine_status`, `created_at`),
  KEY `idx_audit_human_status` (`human_status`, `created_at`),
  KEY `idx_audit_target` (`target_type`, `target_id`),
  KEY `idx_audit_parent` (`parent_audit_id`),
  KEY `idx_audit_trace` (`provider_trace_id`),
  KEY `idx_audit_source` (`source`, `human_status`, `created_at`),
  CONSTRAINT `ck_audit_source` CHECK (`source` IN ('publish', 'report', 'spot_check')),
  CONSTRAINT `ck_audit_machine_status`
    CHECK (`machine_status` IN ('pending', 'passed', 'rejected', 'error')),
  CONSTRAINT `ck_audit_human_status`
    CHECK (`human_status` IN ('pending', 'approved', 'rejected'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='内容审核任务';

CREATE TABLE IF NOT EXISTS `reports` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '举报ID',
  `reporter_id` BIGINT NOT NULL COMMENT '举报用户ID',
  `target_type` VARCHAR(16) NOT NULL COMMENT '目标类型：post|vote',
  `target_id` BIGINT NOT NULL COMMENT '目标业务ID',
  `reason` VARCHAR(64) NOT NULL COMMENT '举报原因',
  `detail` VARCHAR(500) DEFAULT NULL COMMENT '补充说明',
  `status` VARCHAR(16) NOT NULL DEFAULT 'pending' COMMENT '状态：pending|accepted|rejected',
  `handled_by` BIGINT DEFAULT NULL COMMENT '处理人ID',
  `handled_at` DATETIME(3) DEFAULT NULL COMMENT '处理时间',
  `created_by` BIGINT DEFAULT NULL COMMENT '创建人用户ID',
  `updated_by` BIGINT DEFAULT NULL COMMENT '最后修改人用户ID',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_reports_reporter_target` (`reporter_id`, `target_type`, `target_id`),
  KEY `idx_reports_status_created` (`status`, `created_at`),
  KEY `idx_reports_target` (`target_type`, `target_id`),
  CONSTRAINT `ck_reports_target_type` CHECK (`target_type` IN ('post', 'vote')),
  CONSTRAINT `ck_reports_status` CHECK (`status` IN ('pending', 'accepted', 'rejected'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='内容举报';

-- ---------------------------------------------------------------------------
-- 10. 形象配置与媒体清理
-- ---------------------------------------------------------------------------

CREATE TABLE IF NOT EXISTS `pet_avatar_configs` (
  `pet_id` BIGINT NOT NULL COMMENT '宠物ID',
  `base_id` VARCHAR(64) NOT NULL COMMENT '形象基底ID',
  `coat_color` CHAR(7) NOT NULL COMMENT '毛色，#RRGGBB',
  `pattern_id` VARCHAR(64) NOT NULL COMMENT '花纹ID',
  `pattern_color` CHAR(7) DEFAULT NULL COMMENT '花纹颜色，#RRGGBB',
  `eye_color` CHAR(7) NOT NULL COMMENT '眼睛颜色，#RRGGBB',
  `paw_color` CHAR(7) NOT NULL COMMENT '爪垫颜色，#RRGGBB',
  `tail` VARCHAR(32) NOT NULL DEFAULT '' COMMENT '尾巴样式，仅柯基可选',
  `config_json` JSON NOT NULL COMMENT '完整配置快照，唯一事实来源',
  `static_image_url` VARCHAR(512) DEFAULT NULL COMMENT '合成静态图地址',
  `frame_urls` JSON DEFAULT NULL COMMENT '动画帧地址数组',
  `render_status` VARCHAR(16) NOT NULL DEFAULT 'processing' COMMENT '渲染状态：draft|processing|ready|failed',
  `render_task_id` VARCHAR(64) NOT NULL DEFAULT '' COMMENT '渲染任务标识',
  `render_version` VARCHAR(32) NOT NULL DEFAULT '' COMMENT '渲染管线版本',
  `manifest_version` VARCHAR(32) NOT NULL DEFAULT '' COMMENT 'manifest版本',
  `last_error_code` VARCHAR(64) DEFAULT NULL COMMENT '最近失败错误码',
  `created_by` BIGINT DEFAULT NULL COMMENT '创建人用户ID',
  `updated_by` BIGINT DEFAULT NULL COMMENT '最后修改人用户ID',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (`pet_id`),
  KEY `idx_pet_avatar_render_status` (`render_status`, `updated_at`),
  CONSTRAINT `ck_pet_avatar_render_status`
    CHECK (`render_status` IN ('draft', 'processing', 'ready', 'failed'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='宠物形象配置与渲染状态';

CREATE TABLE IF NOT EXISTS `media_cleanup_tasks` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '清理任务ID',
  `storage_type` VARCHAR(16) NOT NULL DEFAULT 'local' COMMENT '存储类型：local|oss',
  `object_key` VARCHAR(255) NOT NULL COMMENT '待删除对象键',
  `status` VARCHAR(16) NOT NULL DEFAULT 'pending' COMMENT '状态：pending|done|failed',
  `retry_count` INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '重试次数',
  `last_error` VARCHAR(500) DEFAULT NULL COMMENT '脱敏错误信息',
  `created_by` BIGINT DEFAULT NULL COMMENT '创建人用户ID',
  `updated_by` BIGINT DEFAULT NULL COMMENT '最后修改人用户ID',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_media_cleanup_object` (`object_key`),
  KEY `idx_media_cleanup_status_retry` (`status`, `retry_count`, `updated_at`),
  CONSTRAINT `ck_media_cleanup_status` CHECK (`status` IN ('pending', 'done', 'failed'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='媒体文件清理任务';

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
  `jump_type` VARCHAR(16) NOT NULL DEFAULT 'none' COMMENT '点击跳转方式：none|page|tab|webview|copy',
  `jump_path` VARCHAR(512) NOT NULL DEFAULT '' COMMENT '点击跳转目标：page/tab 为站内页面路径，webview 为 http(s) 地址，copy 为复制文本',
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
  CONSTRAINT `ck_page_assets_media` CHECK (`media_file_id` > 0),
  CONSTRAINT `ck_page_assets_jump_type`
    CHECK (`jump_type` IN ('none', 'page', 'tab', 'webview', 'copy'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='页面图片配置（分享图、Banner 等按 key 取图，可带点击跳转）';

-- 协议与规范（契约 v0.21 §5.41）：小程序匿名读取，管理端「协议配置」维护。
CREATE TABLE IF NOT EXISTS `pm_policy` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `keyword` VARCHAR(64) NOT NULL COMMENT '稳定协议关键字，小写字母/数字/短横线，创建后不可修改',
  `title` VARCHAR(100) NOT NULL COMMENT '展示名称',
  `content` MEDIUMTEXT NOT NULL COMMENT '富文本 HTML 正文，入库前已过滤脚本与事件属性',
  `enabled` TINYINT(1) NOT NULL DEFAULT 1 COMMENT '是否启用：停用后小程序列表与详情均不可见',
  `sort_order` INT NOT NULL DEFAULT 0 COMMENT '列表排序，小的在前',
  `remark` VARCHAR(255) NOT NULL DEFAULT '' COMMENT '管理备注',
  `created_by` BIGINT DEFAULT NULL COMMENT '创建人（管理端用户ID）',
  `updated_by` BIGINT DEFAULT NULL COMMENT '最后修改人（管理端用户ID）',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_pm_policy_keyword` (`keyword`),
  KEY `idx_pm_policy_enabled_sort` (`enabled`, `sort_order`, `id`),
  CONSTRAINT `ck_pm_policy_keyword`
    CHECK (`keyword` REGEXP '^[a-z0-9][a-z0-9-]{0,63}$')
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='小程序协议与规范（隐私协议、社区规范、免责声明等）';
