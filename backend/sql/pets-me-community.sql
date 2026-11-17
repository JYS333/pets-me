-- Pets Me 宠物社区业务表（schema v2.1，2026-11-16）
--
-- 版本：v2.1（在 v2 基础上落实 2026-11-16 产品/前后端拍板结论）
--       * 审核状态按契约统一为 draft|pending|published|rejected；
--       * 投票理由改为非必填（契约 §5.18）；
--       * 新增关注关系表 pm_user_follow 与粉丝/关注计数；
--       * 性格测试（MBTI）确认进一期，脚本单独执行但必须执行。
-- 校验依据：根目录 PRD.md（产品范围与业务规则优先，已按拍板结论同步）
--          根目录 BACKEND_API_CONTRACT_DRAFT.md（in_review，字段级目标）
--          根目录 BACKEND_API_CONTRACT_DEVELOPMENT.md（§5 领域改造建议、§10.2 拍板结论）
--          后端设计文档：2026-11-16-pets-me-community-schema-design.md（校验与决策记录）
--
-- 执行顺序（全新库）：
--   1. sql/pets-me-front-auth.sql          小程序登录与手机号（pm_user）
--   2. sql/pets-me-community.sql           本文件，社区与个宠业务表 v2.1
--   3. sql/pets-me-community-mbti.sql      性格测试（已确认进一期，必须执行）
--   4. sql/pets-me-community-category-seed.sql  宠物分类示例数据（待产品给正式清单）
--   5. sql/pets-me-community-dicts.sql / -menus.sql / -jobs.sql  后台字典、菜单、定时任务
--
-- 已存在 v1 库：不要重跑本文件（CREATE TABLE IF NOT EXISTS 不会补列），
--   执行 sql/migration/2026-11-16-pm-schema-v2.sql 做幂等升级。
--
-- 通用约定：
--   * 引擎 InnoDB、字符集 utf8mb4，不显式指定排序规则，跟随实例默认（MySQL 8 为
--     utf8mb4_0900_ai_ci），避免在 MySQL 5.7 实例上因未知排序规则失败。
--   * 时间统一 DATETIME(3) 毫秒精度；日期语义统一 DATE。
--   * 主键 ID 全部 BIGINT 自增；对外 JSON 一律字符串化，避免 JS 精度丢失。
--   * 不建外键：RuoYi 基线同样不建 FK，级联与一致性由事务、唯一键和定时补偿任务保证，
--     避免删除/迁移时被 FK 阻塞。所有关系列必须由业务层显式校验归属。
--   * 计数列（posts.like_count、pets.like_count、votes.total_votes、
--     vote_options.vote_count）落库并由同一事务维护；reasonCount 按
--     AGENTS.md §12 仍从 vote_ballots 实时聚合，读查询必须走 vote_id 索引子查询，
--     不做事先全表 GROUP BY。
--   * 状态列使用 VARCHAR 语义枚举而不是 ENUM，便于灰度新增状态；取值用 CHECK 兜底
--     （MySQL 8.0.16+ 生效，5.7 解析后忽略，因此服务端校验仍然是第一道防线）。

SET NAMES utf8mb4;

-- ---------------------------------------------------------------------------
-- 1. 用户资料（契约 UserProfile / UserStats / PublicProfile）
-- ---------------------------------------------------------------------------

CREATE TABLE IF NOT EXISTS `pm_user_profile` (
  `user_id` BIGINT NOT NULL COMMENT 'pm_user.id，认证域主键',
  `nickname` VARCHAR(20) NOT NULL DEFAULT 'pets-me新用户' COMMENT '社区昵称，接口 1-20 字',
  `avatar_url` VARCHAR(512) NOT NULL DEFAULT '' COMMENT '社区头像地址，空串表示无头像',
  `bio` VARCHAR(60) NOT NULL DEFAULT '' COMMENT '个人简介，接口最多 60 字',
  `gender` TINYINT NOT NULL DEFAULT 0 COMMENT '性别：0 不公开、1 男、2 女',
  `is_gender_visible` TINYINT(1) NOT NULL DEFAULT 0 COMMENT '性别是否公开：0 否、1 是；gender=0 时必须为 0',
  `birthday` DATE DEFAULT NULL COMMENT '生日，可空',
  `post_count` INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '已公开帖子数，事务内维护',
  `like_count` INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '帖子累计获赞数，事务内维护',
  `created_vote_count` INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '发起的投票数，事务内维护',
  `pet_count` TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '宠物数（上限 3），事务内维护',
  `follower_count` INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '粉丝数，与 pm_user_follow 同事务维护',
  `following_count` INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '关注数，与 pm_user_follow 同事务维护',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (`user_id`),
  KEY `idx_pm_user_profile_created_at` (`created_at`),
  CONSTRAINT `ck_pm_user_profile_gender` CHECK (`gender` IN (0, 1, 2)),
  CONSTRAINT `ck_pm_user_profile_gender_visible`
    CHECK (`gender` <> 0 OR `is_gender_visible` = 0),
  CONSTRAINT `ck_pm_user_profile_pet_count` CHECK (`pet_count` <= 3)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='小程序用户社区资料';

-- 关注关系（2026-11-16 拍板：按契约 §4.2 的 followerCount 真实实现关注功能）
-- 计数口径：pm_user_profile.follower_count / following_count 与关系表同事务增减；
-- 不能关注自己由 CHECK 兜底；重复关注由联合主键保证幂等。
CREATE TABLE IF NOT EXISTS `pm_user_follow` (
  `follower_id` BIGINT NOT NULL COMMENT '发起关注的用户ID',
  `followee_id` BIGINT NOT NULL COMMENT '被关注的用户ID',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '关注时间',
  PRIMARY KEY (`follower_id`, `followee_id`),
  KEY `idx_pm_user_follow_followee` (`followee_id`, `created_at` DESC, `follower_id`),
  KEY `idx_pm_user_follow_follower` (`follower_id`, `created_at` DESC, `followee_id`),
  CONSTRAINT `ck_pm_user_follow_self` CHECK (`follower_id` <> `followee_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户关注关系';

-- ---------------------------------------------------------------------------
-- 2. 宠物分类树（契约 GET /pet-categories，PRD §5.5 档案“物种/品种”）
--    id 为稳定业务标识：一级 cat/dog/...，二级 cat-1/dog-5/...
--    一级 parent_id 用空串而不是 NULL，既能被联合唯一键约束，也与契约''口径一致。
-- ---------------------------------------------------------------------------

CREATE TABLE IF NOT EXISTS `pm_pet_category` (
  `id` VARCHAR(64) NOT NULL COMMENT '分类ID：一级 cat、二级 cat-1',
  `parent_id` VARCHAR(64) NOT NULL DEFAULT '' COMMENT '父分类ID，一级为空串',
  `level` TINYINT UNSIGNED NOT NULL COMMENT '层级：1 一级、2 二级',
  `code` VARCHAR(32) NOT NULL DEFAULT '' COMMENT '稳定业务标识，一级与 id 一致',
  `name` VARCHAR(64) NOT NULL COMMENT '展示名称',
  `aliases` JSON DEFAULT NULL COMMENT '搜索别名数组，可空',
  `enabled` TINYINT(1) NOT NULL DEFAULT 1 COMMENT '是否可选：0 否、1 是；停用也下发由前端过滤',
  `sort_order` INT NOT NULL DEFAULT 0 COMMENT '同层展示顺序',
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
-- 3. 宠物档案（契约 PetSummary / PetDetail，PRD §5.5）
--    species 列名保留（历史列，语义为一级分类ID：cat|dog|bird|...）；
--    category_id 为二级分类ID，pm_pet_category.id；breed 为分类名快照，避免每次联表。
-- ---------------------------------------------------------------------------

CREATE TABLE IF NOT EXISTS `pets` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '宠物ID',
  `user_id` BIGINT NOT NULL COMMENT '主人用户ID',
  `name` VARCHAR(30) NOT NULL COMMENT '宠物昵称，接口 1-30 字',
  `species` VARCHAR(64) NOT NULL DEFAULT '' COMMENT '一级分类ID（categoryL1Id），历史列名，空串表示未分类',
  `category_id` VARCHAR(64) DEFAULT NULL COMMENT '二级分类ID，pm_pet_category.id',
  `breed` VARCHAR(64) DEFAULT NULL COMMENT '品种名快照（二级分类 name），冗余展示用',
  `gender` VARCHAR(16) NOT NULL DEFAULT 'unknown' COMMENT '性别：male|female|unknown',
  `birthday` DATE DEFAULT NULL COMMENT '生日',
  `home_date` DATE DEFAULT NULL COMMENT '到家日期',
  `neutered` TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否绝育：0 否、1 是',
  `personality` JSON DEFAULT NULL COMMENT '性格标签字符串数组，白名单校验',
  `intro` VARCHAR(120) NOT NULL DEFAULT '' COMMENT '宠物简介，接口最多 120 字',
  `avatar_url` VARCHAR(512) NOT NULL DEFAULT '' COMMENT '封面照片地址',
  `like_count` INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '累计获赞数，与 pet_likes 同事务维护',
  `visibility` VARCHAR(16) NOT NULL DEFAULT 'public' COMMENT '可见性：public|private',
  `status` VARCHAR(16) NOT NULL DEFAULT 'normal' COMMENT '状态：normal|disabled',
  `mbti_type_code` VARCHAR(8) DEFAULT NULL COMMENT '最新性格测试类型词（冗余投影，由 pet_mbti_results 回写）',
  `mbti_tested_at` DATETIME(3) DEFAULT NULL COMMENT '最近性格测试时间（冗余投影，由 pet_mbti_results 回写）',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_pets_user_status` (`user_id`, `status`, `created_at`),
  KEY `idx_pets_public` (`visibility`, `status`, `created_at`),
  KEY `idx_pets_category` (`category_id`),
  KEY `idx_pets_rank` (`species`, `status`, `like_count` DESC),
  CONSTRAINT `ck_pets_gender` CHECK (`gender` IN ('male', 'female', 'unknown')),
  CONSTRAINT `ck_pets_visibility` CHECK (`visibility` IN ('public', 'private')),
  CONSTRAINT `ck_pets_status` CHECK (`status` IN ('normal', 'disabled'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='宠物档案';

CREATE TABLE IF NOT EXISTS `pet_photos` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '宠物照片ID',
  `pet_id` BIGINT NOT NULL COMMENT '宠物ID',
  `media_file_id` BIGINT NOT NULL COMMENT '媒体文件ID，业务唯一可信关联键',
  `url` VARCHAR(512) NOT NULL COMMENT '图片访问地址快照',
  `width` INT UNSIGNED NOT NULL COMMENT '像素宽度',
  `height` INT UNSIGNED NOT NULL COMMENT '像素高度',
  `sort_order` TINYINT UNSIGNED NOT NULL COMMENT '展示顺序，0 至 8',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_pet_photos_order` (`pet_id`, `sort_order`),
  UNIQUE KEY `uk_pet_photos_media` (`pet_id`, `media_file_id`),
  KEY `idx_pet_photos_media` (`media_file_id`),
  CONSTRAINT `ck_pet_photos_order` CHECK (`sort_order` <= 8)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='宠物照片（照片墙候选）';

CREATE TABLE IF NOT EXISTS `pet_photo_walls` (
  `pet_id` BIGINT NOT NULL COMMENT '宠物ID，一宠一墙',
  `layout_id` VARCHAR(32) NOT NULL DEFAULT '' COMMENT '模板ID，例如 4-a、9-b',
  `mode` VARCHAR(16) NOT NULL DEFAULT 'multi' COMMENT '模式：multi 多图模板、single 单图切割',
  `photo_ids` JSON DEFAULT NULL COMMENT '按模板窗口顺序排列的媒体ID数组',
  `single_photo_id` BIGINT DEFAULT NULL COMMENT '单图模式使用的媒体ID',
  `gap` TINYINT UNSIGNED NOT NULL DEFAULT 3 COMMENT '图片间距，当前固定 3',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (`pet_id`),
  CONSTRAINT `ck_pet_photo_walls_mode` CHECK (`mode` IN ('multi', 'single'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='宠物照片墙配置';

-- ---------------------------------------------------------------------------
-- 4. 宠物健康、时间轴、大事年表（PRD §5.5）
-- ---------------------------------------------------------------------------

CREATE TABLE IF NOT EXISTS `pet_care_records` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '健康记录ID',
  `pet_id` BIGINT NOT NULL COMMENT '宠物ID',
  `type` VARCHAR(16) NOT NULL COMMENT '类型：vaccine|deworm',
  `title` VARCHAR(64) NOT NULL COMMENT '记录名称',
  `product_name` VARCHAR(128) DEFAULT NULL COMMENT '产品名称',
  `happened_at` DATE NOT NULL COMMENT '发生日期',
  `next_due_at` DATE DEFAULT NULL COMMENT '下次到期日期',
  `created_by` BIGINT NOT NULL COMMENT '操作用户ID',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_pet_care_pet_happened` (`pet_id`, `happened_at`),
  KEY `idx_pet_care_pet_due` (`pet_id`, `next_due_at`),
  KEY `idx_pet_care_due_type` (`next_due_at`, `type`),
  CONSTRAINT `ck_pet_care_type` CHECK (`type` IN ('vaccine', 'deworm'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='宠物健康记录';

CREATE TABLE IF NOT EXISTS `pet_timeline_items` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '时间轴ID',
  `pet_id` BIGINT NOT NULL COMMENT '宠物ID',
  `happened_at` DATETIME(3) NOT NULL COMMENT '发生时间',
  `content` VARCHAR(200) NOT NULL COMMENT '内容',
  `image_url` VARCHAR(512) DEFAULT NULL COMMENT '图片地址',
  `media_file_id` BIGINT DEFAULT NULL COMMENT '图片媒体ID，可空',
  `ref_post_id` BIGINT DEFAULT NULL COMMENT '关联社区帖子ID',
  `source_type` VARCHAR(16) NOT NULL DEFAULT 'manual' COMMENT '来源：manual|care|milestone|pet',
  `source_id` BIGINT DEFAULT NULL COMMENT '来源业务ID；手动记录为空，唯一键自动放行多条空值',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_pet_timeline_pet_happened` (`pet_id`, `happened_at` DESC, `id` DESC),
  KEY `idx_pet_timeline_post` (`ref_post_id`),
  UNIQUE KEY `uk_pet_timeline_source` (`source_type`, `source_id`),
  CONSTRAINT `ck_pet_timeline_source` CHECK (`source_type` IN ('manual', 'care', 'milestone', 'pet'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='宠物成长时间轴';

CREATE TABLE IF NOT EXISTS `pet_milestones` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '大事年表ID',
  `pet_id` BIGINT NOT NULL COMMENT '宠物ID',
  `type` VARCHAR(16) NOT NULL COMMENT '类型：home|birthday|care|growth|manual',
  `happened_at` DATE NOT NULL COMMENT '发生日期',
  `title` VARCHAR(64) NOT NULL COMMENT '标题',
  `description` VARCHAR(500) DEFAULT NULL COMMENT '描述',
  `image_url` VARCHAR(512) DEFAULT NULL COMMENT '图片地址',
  `media_file_id` BIGINT DEFAULT NULL COMMENT '图片媒体ID，可空',
  `source_type` VARCHAR(16) NOT NULL DEFAULT 'manual' COMMENT '来源类型：manual|care|pet',
  `source_id` BIGINT DEFAULT NULL COMMENT '来源业务ID，空值表示手动添加',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_pet_milestone_pet_happened` (`pet_id`, `happened_at` DESC, `id` DESC),
  UNIQUE KEY `uk_pet_milestone_source` (`source_type`, `source_id`),
  CONSTRAINT `ck_pet_milestone_type`
    CHECK (`type` IN ('home', 'birthday', 'care', 'growth', 'manual')),
  CONSTRAINT `ck_pet_milestone_source` CHECK (`source_type` IN ('manual', 'care', 'pet'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='宠物大事年表';

-- ---------------------------------------------------------------------------
-- 5. 宠物人气：点赞关系与周统计（契约 PUT /pets/{petId}/like、/popularity）
-- ---------------------------------------------------------------------------

CREATE TABLE IF NOT EXISTS `pet_likes` (
  `pet_id` BIGINT NOT NULL COMMENT '宠物ID',
  `user_id` BIGINT NOT NULL COMMENT '点赞用户ID',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '点赞时间',
  PRIMARY KEY (`pet_id`, `user_id`),
  KEY `idx_pet_likes_user_created` (`user_id`, `created_at` DESC),
  KEY `idx_pet_likes_pet_created` (`pet_id`, `created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='宠物点赞关系';

CREATE TABLE IF NOT EXISTS `pet_weekly_stats` (
  `pet_id` BIGINT NOT NULL COMMENT '宠物ID',
  `week_start` DATE NOT NULL COMMENT '自然周起始日（周一）',
  `like_count` INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '该周获赞数，由结算任务写入/刷新',
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (`pet_id`, `week_start`),
  KEY `idx_pet_weekly_rank` (`week_start`, `like_count` DESC, `pet_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='宠物按周获赞统计';

-- ---------------------------------------------------------------------------
-- 6. 榜单：周期批次 + 已发布快照（契约 GET /rankings/pets）
--    发布后名次与获赞数冻结，实时点赞不影响历史榜单。
-- ---------------------------------------------------------------------------

CREATE TABLE IF NOT EXISTS `pet_ranking_periods` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '榜单周期ID',
  `period_type` VARCHAR(8) NOT NULL COMMENT '周期类型：week|month',
  `period_start` DATE NOT NULL COMMENT '统计开始日期（含）',
  `period_end` DATE NOT NULL COMMENT '统计结束日期（含）',
  `category_l1_id` VARCHAR(64) NOT NULL DEFAULT 'all' COMMENT '一级分类ID，all 表示全站榜',
  `status` VARCHAR(16) NOT NULL DEFAULT 'draft' COMMENT '状态：draft|published',
  `published_at` DATETIME(3) DEFAULT NULL COMMENT '发布时间，draft 时为空',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_pet_ranking_period` (`period_type`, `period_start`, `category_l1_id`),
  KEY `idx_pet_ranking_period_published` (`status`, `published_at`),
  CONSTRAINT `ck_pet_ranking_period_type` CHECK (`period_type` IN ('week', 'month')),
  CONSTRAINT `ck_pet_ranking_period_status` CHECK (`status` IN ('draft', 'published')),
  CONSTRAINT `ck_pet_ranking_period_range` CHECK (`period_end` >= `period_start`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='宠物榜单周期批次';

CREATE TABLE IF NOT EXISTS `pet_ranking_snapshots` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '榜单条目ID',
  `period_id` BIGINT NOT NULL COMMENT 'pet_ranking_periods.id',
  `rank_no` SMALLINT UNSIGNED NOT NULL COMMENT '名次，同分并列取相同名次',
  `pet_id` BIGINT NOT NULL COMMENT '宠物ID',
  `owner_id` BIGINT NOT NULL COMMENT '主人用户ID',
  `name_snapshot` VARCHAR(30) NOT NULL COMMENT '宠物名快照',
  `category_id` VARCHAR(64) DEFAULT NULL COMMENT '二级分类ID快照',
  `category_l1_id` VARCHAR(64) NOT NULL DEFAULT '' COMMENT '一级分类ID快照',
  `photo_url` VARCHAR(512) NOT NULL DEFAULT '' COMMENT '榜单头像快照',
  `like_count` INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '本周期获赞数快照',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_pet_ranking_snapshot_rank` (`period_id`, `rank_no`, `pet_id`),
  UNIQUE KEY `uk_pet_ranking_snapshot_pet` (`period_id`, `pet_id`),
  KEY `idx_pet_ranking_snapshot_pet` (`pet_id`),
  CONSTRAINT `ck_pet_ranking_snapshot_rank` CHECK (`rank_no` >= 1)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='宠物榜单已发布快照';

-- ---------------------------------------------------------------------------
-- 7. 媒体文件（契约 MediaFile）
-- ---------------------------------------------------------------------------

CREATE TABLE IF NOT EXISTS `media_files` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '媒体ID，对外为 fileId',
  `owner_user_id` BIGINT NOT NULL COMMENT '上传用户ID',
  `storage_type` VARCHAR(16) NOT NULL DEFAULT 'local' COMMENT '存储类型：local|oss',
  `object_key` VARCHAR(255) NOT NULL COMMENT '服务端对象键，不接受客户端路径',
  `url` VARCHAR(512) NOT NULL COMMENT '公开访问地址',
  `mime` VARCHAR(64) NOT NULL COMMENT 'MIME类型',
  `size` BIGINT UNSIGNED NOT NULL COMMENT '文件字节数',
  `width` INT UNSIGNED NOT NULL COMMENT '像素宽度',
  `height` INT UNSIGNED NOT NULL COMMENT '像素高度',
  `sha256` CHAR(64) DEFAULT NULL COMMENT '文件SHA-256，用于去重与完整性校验',
  `status` VARCHAR(16) NOT NULL DEFAULT 'temporary' COMMENT '状态：temporary|published|rejected',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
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
-- 8. 社区内容：帖子、帖子图片、点赞、推荐流排除
--    posts.species 语义为一级分类ID（契约 categoryL1Id），空串表示未分类；
--    posts.category_id 为二级分类（契约 Post 未下发，供后台筛选和归档使用）；
--    review_status 按契约取 draft|pending|published|rejected（拍板结论：数据库枚举与契约一致，
--    原实现侧 online/offline 已废弃）。管理端「下架」动作统一落 rejected 并在
--    audit_tasks.reject_reason 记录原因；draft 保留给未来的草稿能力，一期不产生。
-- ---------------------------------------------------------------------------

CREATE TABLE IF NOT EXISTS `posts` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '帖子ID',
  `user_id` BIGINT NOT NULL COMMENT '作者用户ID',
  `card_type` VARCHAR(16) NOT NULL COMMENT '卡片类型：image|vote',
  `content` VARCHAR(1000) NOT NULL DEFAULT '' COMMENT '正文摘要，最多 1000 字',
  `cover_url` VARCHAR(512) DEFAULT NULL COMMENT 'Feed封面地址',
  `image_width` INT UNSIGNED DEFAULT NULL COMMENT '封面宽度',
  `image_height` INT UNSIGNED DEFAULT NULL COMMENT '封面高度',
  `species` VARCHAR(64) NOT NULL DEFAULT '' COMMENT '一级分类ID（categoryL1Id），空串表示未分类',
  `category_id` VARCHAR(64) DEFAULT NULL COMMENT '二级分类ID，可空',
  `tags` JSON DEFAULT NULL COMMENT '话题标签字符串数组，PRD §5.2',
  `pet_id` BIGINT DEFAULT NULL COMMENT '关联宠物ID',
  `review_status` VARCHAR(16) NOT NULL DEFAULT 'pending' COMMENT '审核状态：draft|pending|published|rejected',
  `like_count` INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '有效点赞数',
  `published_at` DATETIME(3) DEFAULT NULL COMMENT '首次审核通过时间',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_posts_feed` (`review_status`, `published_at` DESC, `id` DESC),
  KEY `idx_posts_feed_hot` (`review_status`, `like_count` DESC, `published_at` DESC, `id` DESC),
  KEY `idx_posts_card` (`card_type`, `review_status`, `published_at` DESC),
  KEY `idx_posts_user_created` (`user_id`, `created_at` DESC, `id` DESC),
  KEY `idx_posts_pet` (`pet_id`),
  KEY `idx_posts_category` (`species`, `review_status`),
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
  `sort_order` TINYINT UNSIGNED NOT NULL COMMENT '排序，0 至 8，0 为封面',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_post_images_order` (`post_id`, `sort_order`),
  UNIQUE KEY `uk_post_images_media` (`post_id`, `media_file_id`),
  KEY `idx_post_images_media` (`media_file_id`),
  CONSTRAINT `ck_post_images_order` CHECK (`sort_order` <= 8)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='帖子图片';

CREATE TABLE IF NOT EXISTS `post_likes` (
  `post_id` BIGINT NOT NULL COMMENT '帖子ID',
  `user_id` BIGINT NOT NULL COMMENT '点赞用户ID',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '点赞时间',
  PRIMARY KEY (`post_id`, `user_id`),
  KEY `idx_post_likes_user_created` (`user_id`, `created_at` DESC)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='帖子点赞关系';

CREATE TABLE IF NOT EXISTS `feed_dismissals` (
  `user_id` BIGINT NOT NULL COMMENT '用户ID',
  `post_id` BIGINT NOT NULL COMMENT '帖子ID（投票不感兴趣按 vote→post 映射后写入）',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '叉掉时间',
  PRIMARY KEY (`user_id`, `post_id`),
  KEY `idx_feed_dismissals_post` (`post_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='推荐流排除关系';

-- ---------------------------------------------------------------------------
-- 9. 投票（PRD §5.3，契约 Vote / VoteOption / VoteReason）
--    votes.post_id 与 posts.id 一对一；options 每项可选 1 张配图（PRD 要求）。
-- ---------------------------------------------------------------------------

CREATE TABLE IF NOT EXISTS `votes` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '投票ID',
  `post_id` BIGINT NOT NULL COMMENT '关联帖子ID，一对一',
  `question` VARCHAR(100) NOT NULL COMMENT '投票问题，最多 100 字',
  `status` VARCHAR(16) NOT NULL DEFAULT 'open' COMMENT '状态：open|closed|cancelled',
  `deadline_at` DATETIME(3) NOT NULL COMMENT '截止时间',
  `closed_at` DATETIME(3) DEFAULT NULL COMMENT '实际关闭时间，截止任务写入',
  `total_votes` INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '总票数',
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
  `image_file_id` BIGINT DEFAULT NULL COMMENT '选项配图媒体ID（PRD 要求，契约建议补回）',
  `image_url` VARCHAR(512) DEFAULT NULL COMMENT '选项配图地址',
  `vote_count` INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '选项票数',
  `sort_order` TINYINT UNSIGNED NOT NULL COMMENT '排序，0 至 3',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_vote_options_order` (`vote_id`, `sort_order`),
  KEY `idx_vote_options_image` (`image_file_id`),
  CONSTRAINT `ck_vote_options_order` CHECK (`sort_order` <= 3)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='投票选项';

CREATE TABLE IF NOT EXISTS `vote_images` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '投票补充图片ID',
  `vote_id` BIGINT NOT NULL COMMENT '投票ID',
  `media_file_id` BIGINT NOT NULL COMMENT '媒体文件ID',
  `url` VARCHAR(512) NOT NULL COMMENT '图片访问地址快照',
  `width` INT UNSIGNED NOT NULL COMMENT '像素宽度',
  `height` INT UNSIGNED NOT NULL COMMENT '像素高度',
  `sort_order` TINYINT UNSIGNED NOT NULL COMMENT '排序，0 至 2',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_vote_images_order` (`vote_id`, `sort_order`),
  UNIQUE KEY `uk_vote_images_media` (`vote_id`, `media_file_id`),
  KEY `idx_vote_images_media` (`media_file_id`),
  CONSTRAINT `ck_vote_images_order` CHECK (`sort_order` <= 2)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='投票补充图片（0-3 张）';

CREATE TABLE IF NOT EXISTS `vote_ballots` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '选票ID',
  `vote_id` BIGINT NOT NULL COMMENT '投票ID',
  `user_id` BIGINT NOT NULL COMMENT '投票用户ID',
  `option_id` BIGINT NOT NULL COMMENT '投票选项ID',
  `reason` VARCHAR(200) DEFAULT NULL COMMENT '投票理由，非必填（契约 §5.18，2026-11-16 拍板）；NULL 与空串都表示未填写，reasonCount 只统计非空理由',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '提交时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_vote_ballots_user` (`vote_id`, `user_id`),
  KEY `idx_vote_ballots_reason_page` (`vote_id`, `created_at` DESC, `id` DESC),
  KEY `idx_vote_ballots_user` (`user_id`, `created_at` DESC),
  KEY `idx_vote_ballots_option` (`option_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='投票选票与理由';

-- ---------------------------------------------------------------------------
-- 10. 消息、审核与举报（契约 Message，PRD §5.7 / §5.8）
-- ---------------------------------------------------------------------------

CREATE TABLE IF NOT EXISTS `messages` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '消息ID',
  `user_id` BIGINT NOT NULL COMMENT '接收用户ID',
  `message_type` VARCHAR(16) NOT NULL COMMENT '类型：interaction|service|system',
  `title` VARCHAR(100) NOT NULL COMMENT '标题',
  `body` VARCHAR(500) NOT NULL COMMENT '正文',
  `payload` JSON DEFAULT NULL COMMENT '类型化业务载荷',
  `target_type` VARCHAR(16) NOT NULL DEFAULT 'none' COMMENT '跳转目标类型：post|vote|pet|user|none',
  `target_id` BIGINT DEFAULT NULL COMMENT '跳转目标ID，none 时为空',
  `dedupe_key` VARCHAR(128) DEFAULT NULL COMMENT '通知幂等键',
  `is_read` TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否已读：0 否、1 是',
  `read_at` DATETIME(3) DEFAULT NULL COMMENT '已读时间',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_messages_dedupe` (`dedupe_key`),
  KEY `idx_messages_user_page` (`user_id`, `created_at` DESC, `id` DESC),
  KEY `idx_messages_user_type_read` (`user_id`, `message_type`, `is_read`),
  KEY `idx_messages_target` (`target_type`, `target_id`),
  CONSTRAINT `ck_messages_type`
    CHECK (`message_type` IN ('interaction', 'service', 'system')),
  CONSTRAINT `ck_messages_target_type`
    CHECK (`target_type` IN ('post', 'vote', 'pet', 'user', 'none'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='站内消息';

CREATE TABLE IF NOT EXISTS `audit_tasks` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '审核任务ID',
  `target_type` VARCHAR(16) NOT NULL COMMENT '目标类型：post|vote|image|profile',
  `target_id` BIGINT NOT NULL COMMENT '目标业务ID',
  `source` VARCHAR(16) NOT NULL DEFAULT 'publish' COMMENT '任务来源：publish|report|spot_check',
  `machine_status` VARCHAR(16) NOT NULL DEFAULT 'pending' COMMENT '机审状态：pending|passed|rejected|error',
  `human_status` VARCHAR(16) NOT NULL DEFAULT 'pending' COMMENT '人工状态：pending|approved|rejected',
  `reject_reason` VARCHAR(500) DEFAULT NULL COMMENT '驳回原因，人工驳回必填',
  `provider_trace_id` VARCHAR(128) DEFAULT NULL COMMENT '微信审核任务标识（脱敏使用）',
  `operator_id` BIGINT DEFAULT NULL COMMENT '管理端操作人ID',
  `report_id` BIGINT DEFAULT NULL COMMENT '来源举报ID，可空',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  `finished_at` DATETIME(3) DEFAULT NULL COMMENT '完成时间',
  PRIMARY KEY (`id`),
  KEY `idx_audit_machine_status` (`machine_status`, `created_at`),
  KEY `idx_audit_human_status` (`human_status`, `created_at`),
  KEY `idx_audit_target` (`target_type`, `target_id`),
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
-- 11. 形象配置与媒体清理（PRD §5.6）
-- ---------------------------------------------------------------------------

CREATE TABLE IF NOT EXISTS `pet_avatar_configs` (
  `pet_id` BIGINT NOT NULL COMMENT '宠物ID',
  `base_id` VARCHAR(64) NOT NULL COMMENT '形象基底ID',
  `coat_color` CHAR(7) NOT NULL COMMENT '毛色，#RRGGBB',
  `pattern_id` VARCHAR(64) NOT NULL COMMENT '花纹ID',
  `pattern_color` CHAR(7) DEFAULT NULL COMMENT '花纹颜色，#RRGGBB',
  `eye_color` CHAR(7) NOT NULL COMMENT '眼睛颜色，#RRGGBB',
  `paw_color` CHAR(7) NOT NULL COMMENT '爪垫颜色，#RRGGBB',
  `tail` VARCHAR(32) NOT NULL DEFAULT '' COMMENT '尾巴样式，仅柯基可选，其余为空串',
  `config_json` JSON NOT NULL COMMENT '完整配置快照，唯一事实来源',
  `static_image_url` VARCHAR(512) DEFAULT NULL COMMENT '合成静态图地址',
  `frame_urls` JSON DEFAULT NULL COMMENT '动画帧地址数组',
  `render_status` VARCHAR(16) NOT NULL DEFAULT 'processing' COMMENT '渲染状态：draft|processing|ready|failed',
  `render_task_id` VARCHAR(64) NOT NULL DEFAULT '' COMMENT '渲染任务标识',
  `render_version` VARCHAR(32) NOT NULL DEFAULT '' COMMENT '渲染管线版本',
  `manifest_version` VARCHAR(32) NOT NULL DEFAULT '' COMMENT 'manifest版本',
  `last_error_code` VARCHAR(64) DEFAULT NULL COMMENT '最近失败错误码',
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
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_media_cleanup_object` (`object_key`),
  KEY `idx_media_cleanup_status_retry` (`status`, `retry_count`, `updated_at`),
  CONSTRAINT `ck_media_cleanup_status` CHECK (`status` IN ('pending', 'done', 'failed'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='媒体文件清理任务';
