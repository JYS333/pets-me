-- Pets Me 时间线「错位时空」分组（契约 v0.26）。
-- 适用已执行 sql/pets-me-community.sql（v3.0）的现有业务库；全新库直接执行新版主脚本即可，本脚本只对存量库执行一次。
--
-- 规则见 BACKEND_API_CONTRACT_DRAFT.md §5.30.0/§5.30.2/§5.30.4/§5.30.6：
--   * 同一宠物下的手写记录（origin=manual）用同一 spacetime_group_id 扁平分组，每条记录最多属于一个组；
--   * 照顾记录投影（origin=care）不得入组，由 CHECK 约束兜底；
--   * 组内实际有效记录不足 2 条时由服务端自动解散：把剩余记录的 spacetime_group_id 置回 NULL，不保留单条分组；
--   * 主时间线与整组读取统一按 occurred_at DESC, id DESC 排序，created_at 不再参与排序。

ALTER TABLE `pet_timeline_events`
  ADD COLUMN `spacetime_group_id` VARCHAR(64) DEFAULT NULL
    COMMENT '错位时空组ID：同一宠物下的手写记录共享同一值，未分组为 NULL' AFTER `source_care_record_id`;

ALTER TABLE `pet_timeline_events`
  ADD CONSTRAINT `ck_pet_timeline_spacetime_manual`
  CHECK (`spacetime_group_id` IS NULL OR `origin` = 'manual');

-- 排序口径同步调整：occurred_at DESC, id DESC（不再使用 created_at）+ 错位时空分组查找索引
ALTER TABLE `pet_timeline_events`
  DROP INDEX `idx_pet_timeline_order`,
  ADD KEY `idx_pet_timeline_order` (`pet_id`, `occurred_at` DESC, `id` DESC),
  ADD KEY `idx_pet_timeline_spacetime` (`pet_id`, `spacetime_group_id`);
