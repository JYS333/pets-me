-- Pets Me 社区库 schema v1 → v2.1 增量升级（幂等，可重复执行）
--
-- 适用：已经把 sql/pets-me-community.sql 的 v1 版本执行过的库。
-- v2.1 相对 v2 的差异（2026-11-16 拍板结论）：
--   * posts.review_status 枚举改为 draft|pending|published|rejected，存量 online→published、
--     offline→rejected，并替换 CHECK 约束；
--   * vote_ballots.reason 改为非必填（可空）；
--   * pm_user_profile 增加 follower_count / following_count，并新增关注关系表 pm_user_follow（主文件建表）。
--
-- 执行顺序（必须按此顺序）：
--   1. mysql <db> < sql/pets-me-community.sql      -- 主文件只补建「缺失的新表」
--   2. mysql <db> < sql/migration/2026-11-16-pm-schema-v2.sql   -- 本文件，补齐列/索引/约束并回填
--   3. mysql <db> < sql/pets-me-community-mbti.sql              -- 性格测试，已确认进一期
--
-- 为什么先跑主文件：v2 主文件里的 CREATE TABLE IF NOT EXISTS 会创建 pm_pet_category、
-- pet_photos、pet_photo_walls、pet_likes、pet_weekly_stats、pet_ranking_periods、
-- pet_ranking_snapshots、vote_images 等新表，但不会给已存在的旧表补列 —— 旧表的
-- 列/索引/约束变更全部由本文件负责。
--
-- 幂等实现：所有变更都先查 information_schema，缺失才执行；加 CHECK 约束前会先统计
-- 违反约束的存量行，有违规数据时跳过并打印 [WARN]，不会让升级中断。
--
-- 回滚：本文件只新增列/新表/新索引，并把 4 个列放宽、2 个列收窄；
-- 收窄前的原值可以从备份恢复。建议升级前执行一次 mysqldump。
--
-- 目标版本：MySQL 8.0.16+（CHECK 约束生效所需）。5.7 可以执行，CHECK 会被解析后忽略。

SET NAMES utf8mb4;

-- ---------------------------------------------------------------------------
-- 0. 幂等辅助过程
-- ---------------------------------------------------------------------------

DROP PROCEDURE IF EXISTS `pm_add_column_if_missing`;
DROP PROCEDURE IF EXISTS `pm_modify_column_if_exists`;
DROP PROCEDURE IF EXISTS `pm_add_index_if_missing`;
DROP PROCEDURE IF EXISTS `pm_ensure_index`;
DROP PROCEDURE IF EXISTS `pm_add_check_if_missing`;
DROP PROCEDURE IF EXISTS `pm_drop_check_if_exists`;

DELIMITER $$

CREATE PROCEDURE `pm_add_column_if_missing`(
    IN p_table VARCHAR(64),
    IN p_column VARCHAR(64),
    IN p_definition TEXT)
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = DATABASE()
          AND table_name = p_table
          AND column_name = p_column
    ) THEN
        SET @pm_ddl = CONCAT('ALTER TABLE `', p_table, '` ADD COLUMN `',
                             p_column, '` ', p_definition);
        PREPARE pm_stmt FROM @pm_ddl;
        EXECUTE pm_stmt;
        DEALLOCATE PREPARE pm_stmt;
    END IF;
END$$

CREATE PROCEDURE `pm_modify_column_if_exists`(
    IN p_table VARCHAR(64),
    IN p_column VARCHAR(64),
    IN p_definition TEXT)
BEGIN
    IF EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = DATABASE()
          AND table_name = p_table
          AND column_name = p_column
    ) THEN
        SET @pm_ddl = CONCAT('ALTER TABLE `', p_table, '` MODIFY COLUMN `',
                             p_column, '` ', p_definition);
        PREPARE pm_stmt FROM @pm_ddl;
        EXECUTE pm_stmt;
        DEALLOCATE PREPARE pm_stmt;
    END IF;
END$$

CREATE PROCEDURE `pm_add_index_if_missing`(
    IN p_table VARCHAR(64),
    IN p_index VARCHAR(64),
    IN p_definition TEXT)
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM information_schema.statistics
        WHERE table_schema = DATABASE()
          AND table_name = p_table
          AND index_name = p_index
    ) THEN
        SET @pm_ddl = CONCAT('ALTER TABLE `', p_table, '` ADD ', p_definition);
        PREPARE pm_stmt FROM @pm_ddl;
        EXECUTE pm_stmt;
        DEALLOCATE PREPARE pm_stmt;
    END IF;
END$$

CREATE PROCEDURE `pm_ensure_index`(
    IN p_table VARCHAR(64),
    IN p_index VARCHAR(64),
    IN p_columns VARCHAR(255),
    IN p_definition TEXT)
BEGIN
    -- 同名索引可能只有「列不同」这一种差异（v1 的 idx_pets_user_status 就是这种情况），
    -- pm_add_index_if_missing 会因名字已存在而跳过，因此这里比较实际列定义：
    -- 缺失则创建，列不一致则先 DROP 再 CREATE，完全一致则什么都不做（可重复执行）。
    SET @pm_actual_columns = NULL;
    SELECT GROUP_CONCAT(column_name ORDER BY seq_in_index) INTO @pm_actual_columns
      FROM information_schema.statistics
     WHERE table_schema = DATABASE()
       AND table_name = p_table
       AND index_name = p_index;

    IF @pm_actual_columns IS NULL THEN
        SET @pm_ddl = CONCAT('ALTER TABLE `', p_table, '` ADD ', p_definition);
        PREPARE pm_stmt FROM @pm_ddl;
        EXECUTE pm_stmt;
        DEALLOCATE PREPARE pm_stmt;
    ELSEIF @pm_actual_columns <> p_columns THEN
        SET @pm_ddl = CONCAT('ALTER TABLE `', p_table, '` DROP INDEX `', p_index, '`');
        PREPARE pm_stmt FROM @pm_ddl;
        EXECUTE pm_stmt;
        DEALLOCATE PREPARE pm_stmt;

        SET @pm_ddl = CONCAT('ALTER TABLE `', p_table, '` ADD ', p_definition);
        PREPARE pm_stmt FROM @pm_ddl;
        EXECUTE pm_stmt;
        DEALLOCATE PREPARE pm_stmt;
    END IF;
END$$

CREATE PROCEDURE `pm_add_check_if_missing`(
    IN p_table VARCHAR(64),
    IN p_constraint VARCHAR(64),
    IN p_definition VARCHAR(255),
    IN p_violation_sql TEXT)
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM information_schema.table_constraints
        WHERE table_schema = DATABASE()
          AND table_name = p_table
          AND constraint_name = p_constraint
    ) THEN
        SET @pm_violations = 0;
        IF p_violation_sql IS NOT NULL AND p_violation_sql <> '' THEN
            SET @pm_count_sql = CONCAT('SELECT COUNT(*) INTO @pm_violations FROM (',
                                       p_violation_sql, ') pm_v');
            PREPARE pm_stmt FROM @pm_count_sql;
            EXECUTE pm_stmt;
            DEALLOCATE PREPARE pm_stmt;
        END IF;

        IF @pm_violations = 0 THEN
            SET @pm_ddl = CONCAT('ALTER TABLE `', p_table, '` ADD CONSTRAINT `',
                                 p_constraint, '` CHECK (', p_definition, ')');
            PREPARE pm_stmt FROM @pm_ddl;
            EXECUTE pm_stmt;
            DEALLOCATE PREPARE pm_stmt;
        ELSE
            SELECT CONCAT('[WARN] 跳过 CHECK ', p_table, '.', p_constraint,
                          '：存量有 ', @pm_violations, ' 行不满足约束，需先清洗数据') AS pm_migration_warning;
        END IF;
    END IF;
END$$

CREATE PROCEDURE `pm_drop_check_if_exists`(
    IN p_table VARCHAR(64),
    IN p_constraint VARCHAR(64))
BEGIN
    -- 约束定义需要整体替换时使用（例如审核状态枚举从 online/offline 迁移到 published/rejected）。
    IF EXISTS (
        SELECT 1 FROM information_schema.table_constraints
        WHERE table_schema = DATABASE()
          AND table_name = p_table
          AND constraint_name = p_constraint
          AND constraint_type = 'CHECK'
    ) THEN
        SET @pm_ddl = CONCAT('ALTER TABLE `', p_table, '` DROP CHECK `', p_constraint, '`');
        PREPARE pm_stmt FROM @pm_ddl;
        EXECUTE pm_stmt;
        DEALLOCATE PREPARE pm_stmt;
    END IF;
END$$

DELIMITER ;

-- ---------------------------------------------------------------------------
-- 1. 数据预处理（在收窄列宽、加约束之前执行）
-- ---------------------------------------------------------------------------

-- 1.1 昵称按契约收到 20 字符、简介收到 60 字符，先截断超限存量
UPDATE `pm_user_profile`
   SET `nickname` = LEFT(`nickname`, 20)
 WHERE CHAR_LENGTH(`nickname`) > 20;

UPDATE `pm_user_profile`
   SET `bio` = LEFT(`bio`, 60)
 WHERE CHAR_LENGTH(`bio`) > 60;

-- 1.2 旧版把「未关联宠物」写成 species='other'；v2 用空串表示未分类，
--     否则前端拿到 categoryL1Id='other' 无法匹配分类树
UPDATE `pets`  SET `species` = '' WHERE `species` = 'other';
UPDATE `posts` SET `species` = '' WHERE `species` = 'other';

-- ---------------------------------------------------------------------------
-- 2. pm_user_profile：补性别/可见性/生日/宠物数
-- ---------------------------------------------------------------------------

CALL pm_modify_column_if_exists('pm_user_profile', 'nickname',
    'VARCHAR(20) NOT NULL DEFAULT ''pets-me新用户'' COMMENT ''社区昵称，接口 1-20 字''');
CALL pm_modify_column_if_exists('pm_user_profile', 'bio',
    'VARCHAR(60) NOT NULL DEFAULT '''' COMMENT ''个人简介，接口最多 60 字''');

CALL pm_add_column_if_missing('pm_user_profile', 'gender',
    'TINYINT NOT NULL DEFAULT 0 COMMENT ''性别：0 不公开、1 男、2 女''');
CALL pm_add_column_if_missing('pm_user_profile', 'is_gender_visible',
    'TINYINT(1) NOT NULL DEFAULT 0 COMMENT ''性别是否公开：0 否、1 是；gender=0 时必须为 0''');
CALL pm_add_column_if_missing('pm_user_profile', 'birthday',
    'DATE DEFAULT NULL COMMENT ''生日，可空''');
CALL pm_add_column_if_missing('pm_user_profile', 'pet_count',
    'TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT ''宠物数（上限 3），事务内维护''');
CALL pm_add_column_if_missing('pm_user_profile', 'follower_count',
    'INT UNSIGNED NOT NULL DEFAULT 0 COMMENT ''粉丝数，与 pm_user_follow 同事务维护''');
CALL pm_add_column_if_missing('pm_user_profile', 'following_count',
    'INT UNSIGNED NOT NULL DEFAULT 0 COMMENT ''关注数，与 pm_user_follow 同事务维护''');

-- 关注计数口径回填：以现有 pm_user_follow 关系为准重算（首次升级时表为空，结果为 0）
UPDATE `pm_user_profile` p
   SET p.`follower_count` = (
        SELECT COUNT(*) FROM `pm_user_follow` f WHERE f.`followee_id` = p.`user_id`
       ),
       p.`following_count` = (
        SELECT COUNT(*) FROM `pm_user_follow` f WHERE f.`follower_id` = p.`user_id`
       );

CALL pm_add_check_if_missing('pm_user_profile', 'ck_pm_user_profile_gender',
    '`gender` IN (0, 1, 2)',
    'SELECT 1 FROM `pm_user_profile` WHERE `gender` NOT IN (0, 1, 2)');
CALL pm_add_check_if_missing('pm_user_profile', 'ck_pm_user_profile_gender_visible',
    '`gender` <> 0 OR `is_gender_visible` = 0',
    'SELECT 1 FROM `pm_user_profile` WHERE `gender` = 0 AND `is_gender_visible` <> 0');
CALL pm_add_check_if_missing('pm_user_profile', 'ck_pm_user_profile_pet_count',
    '`pet_count` <= 3',
    'SELECT 1 FROM `pm_user_profile` WHERE `pet_count` > 3');

-- ---------------------------------------------------------------------------
-- 3. pets：分类、简介、人气、MBTI 投影（MBTI 已确认进一期）
-- ---------------------------------------------------------------------------

CALL pm_modify_column_if_exists('pets', 'name',
    'VARCHAR(30) NOT NULL COMMENT ''宠物昵称，接口 1-30 字''');
CALL pm_modify_column_if_exists('pets', 'species',
    'VARCHAR(64) NOT NULL DEFAULT '''' COMMENT ''一级分类ID（categoryL1Id），历史列名，空串表示未分类''');
CALL pm_modify_column_if_exists('pets', 'breed',
    'VARCHAR(64) DEFAULT NULL COMMENT ''品种名快照（二级分类 name），冗余展示用''');

CALL pm_add_column_if_missing('pets', 'category_id',
    'VARCHAR(64) DEFAULT NULL COMMENT ''二级分类ID，pm_pet_category.id''');
CALL pm_add_column_if_missing('pets', 'intro',
    'VARCHAR(120) NOT NULL DEFAULT '''' COMMENT ''宠物简介，接口最多 120 字''');
CALL pm_add_column_if_missing('pets', 'like_count',
    'INT UNSIGNED NOT NULL DEFAULT 0 COMMENT ''累计获赞数，与 pet_likes 同事务维护''');
CALL pm_add_column_if_missing('pets', 'mbti_type_code',
    'VARCHAR(8) DEFAULT NULL COMMENT ''最新性格测试类型词（冗余投影，由 pet_mbti_results 回写）''');
CALL pm_add_column_if_missing('pets', 'mbti_tested_at',
    'DATETIME(3) DEFAULT NULL COMMENT ''最近性格测试时间（冗余投影，由 pet_mbti_results 回写）''');

CALL pm_ensure_index('pets', 'idx_pets_user_status', 'user_id,status,created_at',
    'KEY `idx_pets_user_status` (`user_id`, `status`, `created_at`)');
CALL pm_add_index_if_missing('pets', 'idx_pets_category',
    'KEY `idx_pets_category` (`category_id`)');
CALL pm_add_index_if_missing('pets', 'idx_pets_rank',
    'KEY `idx_pets_rank` (`species`, `status`, `like_count` DESC)');

CALL pm_add_check_if_missing('pets', 'ck_pets_gender',
    '`gender` IN (''male'', ''female'', ''unknown'')',
    'SELECT 1 FROM `pets` WHERE `gender` NOT IN (''male'', ''female'', ''unknown'')');
CALL pm_add_check_if_missing('pets', 'ck_pets_visibility',
    '`visibility` IN (''public'', ''private'')',
    'SELECT 1 FROM `pets` WHERE `visibility` NOT IN (''public'', ''private'')');
CALL pm_add_check_if_missing('pets', 'ck_pets_status',
    '`status` IN (''normal'', ''disabled'')',
    'SELECT 1 FROM `pets` WHERE `status` NOT IN (''normal'', ''disabled'')');

-- ---------------------------------------------------------------------------
-- 4. 宠物健康/时间轴/年表：索引与媒体关联
-- ---------------------------------------------------------------------------

CALL pm_add_index_if_missing('pet_care_records', 'idx_pet_care_pet_due',
    'KEY `idx_pet_care_pet_due` (`pet_id`, `next_due_at`)');

CALL pm_add_column_if_missing('pet_timeline_items', 'media_file_id',
    'BIGINT DEFAULT NULL COMMENT ''图片媒体ID，可空''');
CALL pm_add_index_if_missing('pet_timeline_items', 'idx_pet_timeline_post',
    'KEY `idx_pet_timeline_post` (`ref_post_id`)');

CALL pm_add_column_if_missing('pet_milestones', 'media_file_id',
    'BIGINT DEFAULT NULL COMMENT ''图片媒体ID，可空''');

-- ---------------------------------------------------------------------------
-- 5. media_files：去重索引与约束
-- ---------------------------------------------------------------------------

CALL pm_add_index_if_missing('media_files', 'idx_media_files_sha256',
    'KEY `idx_media_files_sha256` (`sha256`)');
CALL pm_add_check_if_missing('media_files', 'ck_media_files_storage',
    '`storage_type` IN (''local'', ''oss'')',
    'SELECT 1 FROM `media_files` WHERE `storage_type` NOT IN (''local'', ''oss'')');
CALL pm_add_check_if_missing('media_files', 'ck_media_files_status',
    '`status` IN (''temporary'', ''published'', ''rejected'')',
    'SELECT 1 FROM `media_files` WHERE `status` NOT IN (''temporary'', ''published'', ''rejected'')');

-- ---------------------------------------------------------------------------
-- 6. posts：二级分类、话题标签、检索与热榜索引
-- ---------------------------------------------------------------------------

CALL pm_modify_column_if_exists('posts', 'species',
    'VARCHAR(64) NOT NULL DEFAULT '''' COMMENT ''一级分类ID（categoryL1Id），空串表示未分类''');
CALL pm_add_column_if_missing('posts', 'category_id',
    'VARCHAR(64) DEFAULT NULL COMMENT ''二级分类ID，可空''');
CALL pm_add_column_if_missing('posts', 'tags',
    'JSON DEFAULT NULL COMMENT ''话题标签字符串数组，PRD §5.2''');

CALL pm_add_index_if_missing('posts', 'idx_posts_feed_hot',
    'KEY `idx_posts_feed_hot` (`review_status`, `like_count` DESC, `published_at` DESC, `id` DESC)');
CALL pm_add_index_if_missing('posts', 'idx_posts_card',
    'KEY `idx_posts_card` (`card_type`, `review_status`, `published_at` DESC)');
CALL pm_add_index_if_missing('posts', 'idx_posts_category',
    'KEY `idx_posts_category` (`species`, `review_status`)');
CALL pm_add_index_if_missing('posts', 'ft_posts_content',
    'FULLTEXT KEY `ft_posts_content` (`content`) WITH PARSER ngram');

CALL pm_add_check_if_missing('posts', 'ck_posts_card_type',
    '`card_type` IN (''image'', ''vote'')',
    'SELECT 1 FROM `posts` WHERE `card_type` NOT IN (''image'', ''vote'')');

-- 审核状态统一为契约枚举 draft|pending|published|rejected（2026-11-16 拍板：数据库枚举与契约一致）
-- 1) 先同步列注释（列定义只有注释变化，MODIFY 幂等）
CALL pm_modify_column_if_exists('posts', 'review_status',
    'VARCHAR(16) NOT NULL DEFAULT ''pending'' COMMENT ''审核状态：draft|pending|published|rejected''');
-- 2) 摘掉旧约束（早期 v2 版本可能已建过旧枚举约束）
CALL pm_drop_check_if_exists('posts', 'ck_posts_review_status');
-- 3) 再迁移存量值：online → published，offline（下架）→ rejected，其余脏值 → pending
UPDATE `posts` SET `review_status` = 'published' WHERE `review_status` = 'online';
UPDATE `posts` SET `review_status` = 'rejected'  WHERE `review_status` = 'offline';
UPDATE `posts` SET `review_status` = 'pending'
 WHERE `review_status` NOT IN ('draft', 'pending', 'published', 'rejected');
-- 4) 最后加新约束（此时存量已合规）
CALL pm_add_check_if_missing('posts', 'ck_posts_review_status',
    '`review_status` IN (''draft'', ''pending'', ''published'', ''rejected'')',
    'SELECT 1 FROM `posts` WHERE `review_status` NOT IN (''draft'', ''pending'', ''published'', ''rejected'')');

-- ---------------------------------------------------------------------------
-- 7. post_images：同帖重复媒体去重
-- ---------------------------------------------------------------------------

CALL pm_add_index_if_missing('post_images', 'uk_post_images_media',
    'UNIQUE KEY `uk_post_images_media` (`post_id`, `media_file_id`)');
CALL pm_add_check_if_missing('post_images', 'ck_post_images_order',
    '`sort_order` <= 8',
    'SELECT 1 FROM `post_images` WHERE `sort_order` > 8');

-- ---------------------------------------------------------------------------
-- 8. votes / vote_options / vote_ballots：关闭事实与索引
-- ---------------------------------------------------------------------------

CALL pm_add_column_if_missing('votes', 'closed_at',
    'DATETIME(3) DEFAULT NULL COMMENT ''实际关闭时间，截止任务写入''');

-- 已关闭投票补 closed_at 事实（用最后一次更新时间近似，仅用于报表口径）
UPDATE `votes`
   SET `closed_at` = `updated_at`
 WHERE `status` = 'closed'
   AND `closed_at` IS NULL;

CALL pm_add_check_if_missing('votes', 'ck_votes_status',
    '`status` IN (''open'', ''closed'', ''cancelled'')',
    'SELECT 1 FROM `votes` WHERE `status` NOT IN (''open'', ''closed'', ''cancelled'')');

CALL pm_add_check_if_missing('vote_options', 'ck_vote_options_order',
    '`sort_order` <= 3',
    'SELECT 1 FROM `vote_options` WHERE `sort_order` > 3');

CALL pm_add_index_if_missing('vote_ballots', 'idx_vote_ballots_option',
    'KEY `idx_vote_ballots_option` (`option_id`)');

-- 投票理由改为非必填（2026-11-16 拍板：按契约 §5.18，PRD §5.3 的“必填”改为“可为空”）
-- 存量空串保持空串，不改成 NULL；接口层把 NULL 与空串统一归一化为空字符串。
CALL pm_modify_column_if_exists('vote_ballots', 'reason',
    'VARCHAR(200) DEFAULT NULL COMMENT ''投票理由，非必填（契约 §5.18，2026-11-16 拍板）；NULL 与空串都表示未填写，reasonCount 只统计非空理由''');

-- ---------------------------------------------------------------------------
-- 9. messages / audit_tasks / reports：跳转字段与来源
-- ---------------------------------------------------------------------------

CALL pm_add_column_if_missing('messages', 'target_type',
    'VARCHAR(16) NOT NULL DEFAULT ''none'' COMMENT ''跳转目标类型：post|vote|pet|user|none''');
CALL pm_add_column_if_missing('messages', 'target_id',
    'BIGINT DEFAULT NULL COMMENT ''跳转目标ID，none 时为空''');
CALL pm_add_index_if_missing('messages', 'idx_messages_target',
    'KEY `idx_messages_target` (`target_type`, `target_id`)');

CALL pm_add_check_if_missing('messages', 'ck_messages_type',
    '`message_type` IN (''interaction'', ''service'', ''system'')',
    'SELECT 1 FROM `messages` WHERE `message_type` NOT IN (''interaction'', ''service'', ''system'')');
CALL pm_add_check_if_missing('messages', 'ck_messages_target_type',
    '`target_type` IN (''post'', ''vote'', ''pet'', ''user'', ''none'')',
    'SELECT 1 FROM `messages` WHERE `target_type` NOT IN (''post'', ''vote'', ''pet'', ''user'', ''none'')');

CALL pm_add_column_if_missing('audit_tasks', 'source',
    'VARCHAR(16) NOT NULL DEFAULT ''publish'' COMMENT ''任务来源：publish|report|spot_check''');
CALL pm_add_column_if_missing('audit_tasks', 'report_id',
    'BIGINT DEFAULT NULL COMMENT ''来源举报ID，可空''');
CALL pm_add_index_if_missing('audit_tasks', 'idx_audit_source',
    'KEY `idx_audit_source` (`source`, `human_status`, `created_at`)');

CALL pm_add_check_if_missing('audit_tasks', 'ck_audit_source',
    '`source` IN (''publish'', ''report'', ''spot_check'')',
    'SELECT 1 FROM `audit_tasks` WHERE `source` NOT IN (''publish'', ''report'', ''spot_check'')');
CALL pm_add_check_if_missing('audit_tasks', 'ck_audit_machine_status',
    '`machine_status` IN (''pending'', ''passed'', ''rejected'', ''error'')',
    'SELECT 1 FROM `audit_tasks` WHERE `machine_status` NOT IN (''pending'', ''passed'', ''rejected'', ''error'')');
CALL pm_add_check_if_missing('audit_tasks', 'ck_audit_human_status',
    '`human_status` IN (''pending'', ''approved'', ''rejected'')',
    'SELECT 1 FROM `audit_tasks` WHERE `human_status` NOT IN (''pending'', ''approved'', ''rejected'')');

CALL pm_add_check_if_missing('reports', 'ck_reports_target_type',
    '`target_type` IN (''post'', ''vote'')',
    'SELECT 1 FROM `reports` WHERE `target_type` NOT IN (''post'', ''vote'')');
CALL pm_add_check_if_missing('reports', 'ck_reports_status',
    '`status` IN (''pending'', ''accepted'', ''rejected'')',
    'SELECT 1 FROM `reports` WHERE `status` NOT IN (''pending'', ''accepted'', ''rejected'')');

-- ---------------------------------------------------------------------------
-- 10. pet_avatar_configs：非柯基尾巴为空串
-- ---------------------------------------------------------------------------

CALL pm_modify_column_if_exists('pet_avatar_configs', 'tail',
    'VARCHAR(32) NOT NULL DEFAULT '''' COMMENT ''尾巴样式，仅柯基可选，其余为空串''');
CALL pm_modify_column_if_exists('pet_avatar_configs', 'render_task_id',
    'VARCHAR(64) NOT NULL DEFAULT '''' COMMENT ''渲染任务标识''');
CALL pm_modify_column_if_exists('pet_avatar_configs', 'render_version',
    'VARCHAR(32) NOT NULL DEFAULT '''' COMMENT ''渲染管线版本''');
CALL pm_modify_column_if_exists('pet_avatar_configs', 'manifest_version',
    'VARCHAR(32) NOT NULL DEFAULT '''' COMMENT ''manifest版本''');

CALL pm_add_check_if_missing('pet_avatar_configs', 'ck_pet_avatar_render_status',
    '`render_status` IN (''draft'', ''processing'', ''ready'', ''failed'')',
    'SELECT 1 FROM `pet_avatar_configs` WHERE `render_status` NOT IN (''draft'', ''processing'', ''ready'', ''failed'')');

-- ---------------------------------------------------------------------------
-- 11. media_cleanup_tasks：状态约束
-- ---------------------------------------------------------------------------

CALL pm_add_check_if_missing('media_cleanup_tasks', 'ck_media_cleanup_status',
    '`status` IN (''pending'', ''done'', ''failed'')',
    'SELECT 1 FROM `media_cleanup_tasks` WHERE `status` NOT IN (''pending'', ''done'', ''failed'')');

-- ---------------------------------------------------------------------------
-- 12. 升级后自检：缺失列/约束应为空
-- ---------------------------------------------------------------------------

SELECT 'schema v2 校验：以下查询应全部返回 0' AS pm_migration_note;

SELECT COUNT(*) AS missing_columns
  FROM (
    SELECT 'pm_user_profile' AS t, 'gender' AS c UNION ALL
    SELECT 'pm_user_profile', 'is_gender_visible' UNION ALL
    SELECT 'pm_user_profile', 'birthday' UNION ALL
    SELECT 'pm_user_profile', 'pet_count' UNION ALL
    SELECT 'pm_user_profile', 'follower_count' UNION ALL
    SELECT 'pm_user_profile', 'following_count' UNION ALL
    SELECT 'pets', 'category_id' UNION ALL
    SELECT 'pets', 'intro' UNION ALL
    SELECT 'pets', 'like_count' UNION ALL
    SELECT 'posts', 'category_id' UNION ALL
    SELECT 'posts', 'tags' UNION ALL
    SELECT 'votes', 'closed_at' UNION ALL
    SELECT 'messages', 'target_type' UNION ALL
    SELECT 'messages', 'target_id' UNION ALL
    SELECT 'audit_tasks', 'source' UNION ALL
    SELECT 'audit_tasks', 'report_id'
  ) expected
 WHERE NOT EXISTS (
    SELECT 1 FROM information_schema.columns c
     WHERE c.table_schema = DATABASE()
       AND c.table_name = expected.t
       AND c.column_name = expected.c
 );

SELECT COUNT(*) AS missing_tables
  FROM (
    SELECT 'pm_pet_category' AS t UNION ALL
    SELECT 'pet_photos' UNION ALL
    SELECT 'pet_photo_walls' UNION ALL
    SELECT 'pet_likes' UNION ALL
    SELECT 'pet_weekly_stats' UNION ALL
    SELECT 'pet_ranking_periods' UNION ALL
    SELECT 'pet_ranking_snapshots' UNION ALL
    SELECT 'vote_images' UNION ALL
    SELECT 'pm_user_follow'
  ) expected
 WHERE NOT EXISTS (
    SELECT 1 FROM information_schema.tables t
     WHERE t.table_schema = DATABASE()
       AND t.table_name = expected.t
 );

-- 审核状态枚举迁移结果：两行都应为 0
SELECT COUNT(*) AS legacy_review_status_rows
  FROM `posts`
 WHERE `review_status` IN ('online', 'offline');

DROP PROCEDURE IF EXISTS `pm_add_column_if_missing`;
DROP PROCEDURE IF EXISTS `pm_modify_column_if_exists`;
DROP PROCEDURE IF EXISTS `pm_add_index_if_missing`;
DROP PROCEDURE IF EXISTS `pm_ensure_index`;
DROP PROCEDURE IF EXISTS `pm_add_check_if_missing`;
DROP PROCEDURE IF EXISTS `pm_drop_check_if_exists`;
