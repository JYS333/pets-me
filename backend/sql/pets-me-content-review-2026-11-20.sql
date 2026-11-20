-- Pets Me 内容审核与通知修复。
-- 适用已执行 sql/pets-me-community.sql 的现有业务库；全新库直接执行新版主脚本即可。
-- 执行前请确认目标库，本脚本只做一次结构升级。

ALTER TABLE `messages`
  DROP CHECK `ck_messages_target_type`,
  ADD CONSTRAINT `ck_messages_target_type`
    CHECK (`target_type` IN ('post', 'vote', 'post_review', 'vote_review', 'pet', 'user', 'none'));

ALTER TABLE `audit_tasks`
  ADD COLUMN `parent_audit_id` BIGINT DEFAULT NULL COMMENT '图片子任务所属内容审核主任务' AFTER `provider_trace_id`,
  ADD KEY `idx_audit_parent` (`parent_audit_id`),
  ADD KEY `idx_audit_trace` (`provider_trace_id`);
