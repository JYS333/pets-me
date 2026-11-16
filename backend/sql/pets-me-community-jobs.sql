-- 在 RuoYi 管理库（包含 sys_job）执行。
-- invoke_target 必须位于 com.ruoyi.quartz.task 白名单包。

INSERT INTO sys_job (
  job_name,
  job_group,
  invoke_target,
  cron_expression,
  misfire_policy,
  concurrent,
  status,
  create_by,
  create_time,
  remark
) VALUES
  ('宠物投票截止扫描', 'PET_COMMUNITY', 'petsCommunityTask.closeVotes()',
   '0 */1 * * * ?', '3', '1', '0', 'admin', CURRENT_TIMESTAMP, '每分钟关闭到期投票'),
  ('宠物健康提醒', 'PET_COMMUNITY', 'petsCommunityTask.careReminders()',
   '0 0 9 * * ?', '3', '1', '0', 'admin', CURRENT_TIMESTAMP, '每天发送七日内健康提醒'),
  ('宠物生日大事记', 'PET_COMMUNITY', 'petsCommunityTask.birthdayMilestones()',
   '0 10 9 * * ?', '3', '1', '0', 'admin', CURRENT_TIMESTAMP, '每天生成生日事件'),
  ('宠物媒体清理', 'PET_COMMUNITY', 'petsCommunityTask.mediaCleanup()',
   '0 */5 * * * ?', '3', '1', '0', 'admin', CURRENT_TIMESTAMP, '每五分钟清理临时及删除文件')
ON DUPLICATE KEY UPDATE
  invoke_target = VALUES(invoke_target),
  cron_expression = VALUES(cron_expression),
  misfire_policy = VALUES(misfire_policy),
  concurrent = VALUES(concurrent),
  status = VALUES(status),
  remark = VALUES(remark);
