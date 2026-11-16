-- Pets Me 宠物社区业务表
-- 执行顺序：
--   1. pets-me-front-auth.sql
--   2. pets-me-community.sql
-- 目标库需与 ruoyi-front 的 RUOYI_FRONT_DB_URL 保持一致。

SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS `pm_user_profile` (
  `user_id` BIGINT NOT NULL COMMENT 'pm_user.id',
  `nickname` VARCHAR(30) NOT NULL DEFAULT 'pets-me新用户' COMMENT '社区昵称',
  `avatar_url` VARCHAR(512) NOT NULL DEFAULT '' COMMENT '社区头像地址',
  `bio` VARCHAR(120) NOT NULL DEFAULT '' COMMENT '个人简介',
  `post_count` INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '已公开帖子数',
  `like_count` INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '收到的有效点赞数',
  `created_vote_count` INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '发起的投票数',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (`user_id`),
  KEY `idx_pm_user_profile_created_at` (`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='小程序用户社区资料';

CREATE TABLE IF NOT EXISTS `pets` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '宠物ID',
  `user_id` BIGINT NOT NULL COMMENT '主人用户ID',
  `name` VARCHAR(20) NOT NULL COMMENT '宠物昵称',
  `species` VARCHAR(16) NOT NULL COMMENT '物种：cat|dog|other',
  `breed` VARCHAR(30) NOT NULL COMMENT '品种',
  `gender` VARCHAR(16) NOT NULL DEFAULT 'unknown' COMMENT '性别：male|female|unknown',
  `birthday` DATE DEFAULT NULL COMMENT '生日',
  `home_date` DATE DEFAULT NULL COMMENT '到家日期',
  `neutered` TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否绝育：0否，1是',
  `personality` JSON DEFAULT NULL COMMENT '性格标签字符串数组',
  `avatar_url` VARCHAR(512) NOT NULL DEFAULT '' COMMENT '头像地址',
  `visibility` VARCHAR(16) NOT NULL DEFAULT 'public' COMMENT '可见性：public|private',
  `status` VARCHAR(16) NOT NULL DEFAULT 'normal' COMMENT '状态：normal|disabled',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_pets_user_status` (`user_id`, `status`),
  KEY `idx_pets_public` (`visibility`, `status`, `created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='宠物档案';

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
  KEY `idx_pet_care_due_type` (`next_due_at`, `type`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='宠物健康记录';

CREATE TABLE IF NOT EXISTS `pet_timeline_items` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '时间轴ID',
  `pet_id` BIGINT NOT NULL COMMENT '宠物ID',
  `happened_at` DATETIME(3) NOT NULL COMMENT '发生时间',
  `content` VARCHAR(200) NOT NULL COMMENT '内容',
  `image_url` VARCHAR(512) DEFAULT NULL COMMENT '图片地址',
  `ref_post_id` BIGINT DEFAULT NULL COMMENT '关联社区帖子ID',
  `source_type` VARCHAR(16) NOT NULL DEFAULT 'manual' COMMENT '来源：manual|care|milestone',
  `source_id` BIGINT DEFAULT NULL COMMENT '来源业务ID',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_pet_timeline_pet_happened` (`pet_id`, `happened_at` DESC, `id` DESC),
  UNIQUE KEY `uk_pet_timeline_source` (`source_type`, `source_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='宠物成长时间轴';

CREATE TABLE IF NOT EXISTS `pet_milestones` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '大事年表ID',
  `pet_id` BIGINT NOT NULL COMMENT '宠物ID',
  `type` VARCHAR(16) NOT NULL COMMENT '类型：home|birthday|care|growth|manual',
  `happened_at` DATE NOT NULL COMMENT '发生日期',
  `title` VARCHAR(64) NOT NULL COMMENT '标题',
  `description` VARCHAR(500) DEFAULT NULL COMMENT '描述',
  `image_url` VARCHAR(512) DEFAULT NULL COMMENT '图片地址',
  `source_type` VARCHAR(16) NOT NULL DEFAULT 'manual' COMMENT '来源类型',
  `source_id` BIGINT DEFAULT NULL COMMENT '来源业务ID',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_pet_milestone_pet_happened` (`pet_id`, `happened_at` DESC, `id` DESC),
  UNIQUE KEY `uk_pet_milestone_source` (`source_type`, `source_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='宠物大事年表';

CREATE TABLE IF NOT EXISTS `media_files` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '媒体ID，对外为fileId',
  `owner_user_id` BIGINT NOT NULL COMMENT '上传用户ID',
  `storage_type` VARCHAR(16) NOT NULL DEFAULT 'local' COMMENT '存储类型：local|oss',
  `object_key` VARCHAR(255) NOT NULL COMMENT '服务端对象键',
  `url` VARCHAR(512) NOT NULL COMMENT '公开访问地址',
  `mime` VARCHAR(64) NOT NULL COMMENT 'MIME类型',
  `size` BIGINT UNSIGNED NOT NULL COMMENT '文件字节数',
  `width` INT UNSIGNED NOT NULL COMMENT '像素宽度',
  `height` INT UNSIGNED NOT NULL COMMENT '像素高度',
  `sha256` CHAR(64) DEFAULT NULL COMMENT '文件SHA-256',
  `status` VARCHAR(16) NOT NULL DEFAULT 'temporary' COMMENT '状态：temporary|published|rejected',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  `expires_at` DATETIME(3) DEFAULT NULL COMMENT '临时文件过期时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_media_files_object_key` (`object_key`),
  KEY `idx_media_files_owner_status` (`owner_user_id`, `status`, `created_at`),
  KEY `idx_media_files_expires` (`status`, `expires_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='媒体文件';

CREATE TABLE IF NOT EXISTS `posts` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '帖子ID',
  `user_id` BIGINT NOT NULL COMMENT '作者用户ID',
  `card_type` VARCHAR(16) NOT NULL COMMENT '卡片类型：image|vote',
  `content` VARCHAR(1000) NOT NULL DEFAULT '' COMMENT '正文',
  `cover_url` VARCHAR(512) DEFAULT NULL COMMENT 'Feed封面地址',
  `image_width` INT UNSIGNED DEFAULT NULL COMMENT '封面宽度',
  `image_height` INT UNSIGNED DEFAULT NULL COMMENT '封面高度',
  `species` VARCHAR(16) NOT NULL DEFAULT 'other' COMMENT '关联物种：cat|dog|other',
  `pet_id` BIGINT DEFAULT NULL COMMENT '关联宠物ID',
  `review_status` VARCHAR(16) NOT NULL DEFAULT 'pending' COMMENT '审核状态：pending|online|offline|rejected',
  `like_count` INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '有效点赞数',
  `published_at` DATETIME(3) DEFAULT NULL COMMENT '首次审核通过时间',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_posts_feed` (`review_status`, `published_at` DESC, `id` DESC),
  KEY `idx_posts_user_created` (`user_id`, `created_at` DESC, `id` DESC),
  KEY `idx_posts_pet` (`pet_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='社区帖子';

CREATE TABLE IF NOT EXISTS `post_images` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '帖子图片ID',
  `post_id` BIGINT NOT NULL COMMENT '帖子ID',
  `media_file_id` BIGINT NOT NULL COMMENT '媒体文件ID',
  `image_url` VARCHAR(512) NOT NULL COMMENT '图片地址',
  `width` INT UNSIGNED NOT NULL COMMENT '像素宽度',
  `height` INT UNSIGNED NOT NULL COMMENT '像素高度',
  `sort_order` TINYINT UNSIGNED NOT NULL COMMENT '排序，0至8',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_post_images_order` (`post_id`, `sort_order`),
  KEY `idx_post_images_media` (`media_file_id`)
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
  `post_id` BIGINT NOT NULL COMMENT '帖子ID',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '叉掉时间',
  PRIMARY KEY (`user_id`, `post_id`),
  KEY `idx_feed_dismissals_post` (`post_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='推荐流排除关系';

CREATE TABLE IF NOT EXISTS `votes` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '投票ID',
  `post_id` BIGINT NOT NULL COMMENT '关联帖子ID',
  `question` VARCHAR(100) NOT NULL COMMENT '投票问题',
  `status` VARCHAR(16) NOT NULL DEFAULT 'open' COMMENT '状态：open|closed|cancelled',
  `deadline_at` DATETIME(3) NOT NULL COMMENT '截止时间',
  `total_votes` INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '总票数',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_votes_post_id` (`post_id`),
  KEY `idx_votes_status_deadline` (`status`, `deadline_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='社区投票';

CREATE TABLE IF NOT EXISTS `vote_options` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '投票选项ID',
  `vote_id` BIGINT NOT NULL COMMENT '投票ID',
  `text` VARCHAR(30) NOT NULL COMMENT '选项文案',
  `image_file_id` BIGINT DEFAULT NULL COMMENT '选项图片媒体ID',
  `image_url` VARCHAR(512) DEFAULT NULL COMMENT '选项图片地址',
  `vote_count` INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '选项票数',
  `sort_order` TINYINT UNSIGNED NOT NULL COMMENT '排序，0至3',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_vote_options_order` (`vote_id`, `sort_order`),
  KEY `idx_vote_options_image` (`image_file_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='投票选项';

CREATE TABLE IF NOT EXISTS `vote_ballots` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '选票ID',
  `vote_id` BIGINT NOT NULL COMMENT '投票ID',
  `user_id` BIGINT NOT NULL COMMENT '投票用户ID',
  `option_id` BIGINT NOT NULL COMMENT '投票选项ID',
  `reason` VARCHAR(200) NOT NULL COMMENT '投票理由',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '提交时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_vote_ballots_user` (`vote_id`, `user_id`),
  KEY `idx_vote_ballots_reason_page` (`vote_id`, `created_at` DESC, `id` DESC),
  KEY `idx_vote_ballots_user` (`user_id`, `created_at` DESC)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='投票选票与理由';

CREATE TABLE IF NOT EXISTS `messages` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '消息ID',
  `user_id` BIGINT NOT NULL COMMENT '接收用户ID',
  `message_type` VARCHAR(16) NOT NULL COMMENT '类型：interaction|service|system',
  `title` VARCHAR(100) NOT NULL COMMENT '标题',
  `body` VARCHAR(500) NOT NULL COMMENT '正文',
  `payload` JSON DEFAULT NULL COMMENT '类型化业务载荷',
  `dedupe_key` VARCHAR(128) DEFAULT NULL COMMENT '通知幂等键',
  `is_read` TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否已读：0否，1是',
  `read_at` DATETIME(3) DEFAULT NULL COMMENT '已读时间',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_messages_dedupe` (`dedupe_key`),
  KEY `idx_messages_user_page` (`user_id`, `created_at` DESC, `id` DESC),
  KEY `idx_messages_user_type_read` (`user_id`, `message_type`, `is_read`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='站内消息';

CREATE TABLE IF NOT EXISTS `audit_tasks` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '审核任务ID',
  `target_type` VARCHAR(16) NOT NULL COMMENT '目标类型：post|vote|image|profile',
  `target_id` BIGINT NOT NULL COMMENT '目标业务ID',
  `machine_status` VARCHAR(16) NOT NULL DEFAULT 'pending' COMMENT '机审状态：pending|passed|rejected|error',
  `human_status` VARCHAR(16) NOT NULL DEFAULT 'pending' COMMENT '人工状态：pending|approved|rejected',
  `reject_reason` VARCHAR(500) DEFAULT NULL COMMENT '驳回原因',
  `provider_trace_id` VARCHAR(128) DEFAULT NULL COMMENT '微信审核任务标识',
  `operator_id` BIGINT DEFAULT NULL COMMENT '管理端操作人ID',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  `finished_at` DATETIME(3) DEFAULT NULL COMMENT '完成时间',
  PRIMARY KEY (`id`),
  KEY `idx_audit_machine_status` (`machine_status`, `created_at`),
  KEY `idx_audit_human_status` (`human_status`, `created_at`),
  KEY `idx_audit_target` (`target_type`, `target_id`)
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
  KEY `idx_reports_target` (`target_type`, `target_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='内容举报';

CREATE TABLE IF NOT EXISTS `pet_avatar_configs` (
  `pet_id` BIGINT NOT NULL COMMENT '宠物ID',
  `base_id` VARCHAR(64) NOT NULL COMMENT '形象基底ID',
  `coat_color` CHAR(7) NOT NULL COMMENT '毛色',
  `pattern_id` VARCHAR(64) NOT NULL COMMENT '花纹ID',
  `pattern_color` CHAR(7) DEFAULT NULL COMMENT '花纹颜色',
  `eye_color` CHAR(7) NOT NULL COMMENT '眼睛颜色',
  `paw_color` CHAR(7) NOT NULL COMMENT '爪垫颜色',
  `tail` VARCHAR(32) NOT NULL COMMENT '尾巴样式',
  `config_json` JSON NOT NULL COMMENT '完整配置快照',
  `static_image_url` VARCHAR(512) DEFAULT NULL COMMENT '合成静态图地址',
  `frame_urls` JSON DEFAULT NULL COMMENT '动画帧地址数组',
  `render_status` VARCHAR(16) NOT NULL DEFAULT 'processing' COMMENT '渲染状态：draft|processing|ready|failed',
  `render_task_id` VARCHAR(64) NOT NULL COMMENT '渲染任务标识',
  `render_version` VARCHAR(32) NOT NULL COMMENT '渲染管线版本',
  `manifest_version` VARCHAR(32) NOT NULL COMMENT 'manifest版本',
  `last_error_code` VARCHAR(64) DEFAULT NULL COMMENT '最近失败错误码',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (`pet_id`),
  KEY `idx_pet_avatar_render_status` (`render_status`, `updated_at`)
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
  KEY `idx_media_cleanup_status_retry` (`status`, `retry_count`, `updated_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='媒体文件清理任务';
