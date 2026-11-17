-- 在 RuoYi 管理库（包含 sys_dict_type、sys_dict_data）执行。

INSERT INTO sys_dict_type
  (dict_name, dict_type, status, create_by, create_time, remark)
VALUES
  ('宠物物种', 'pets_species', '0', 'admin', CURRENT_TIMESTAMP, '一级分类ID；正式清单以 pm_pet_category 为准'),
  ('宠物性别', 'pets_gender', '0', 'admin', CURRENT_TIMESTAMP, 'male/female/unknown'),
  ('宠物可见性', 'pets_visibility', '0', 'admin', CURRENT_TIMESTAMP, 'public/private'),
  ('宠物状态', 'pets_pet_status', '0', 'admin', CURRENT_TIMESTAMP, 'normal/disabled'),
  ('健康记录类型', 'pets_care_type', '0', 'admin', CURRENT_TIMESTAMP, 'vaccine/deworm'),
  ('卡片类型', 'pets_card_type', '0', 'admin', CURRENT_TIMESTAMP, 'image/vote'),
  ('审核状态', 'pets_review_status', '0', 'admin', CURRENT_TIMESTAMP, 'draft/pending/published/rejected'),
  ('媒体状态', 'pets_media_status', '0', 'admin', CURRENT_TIMESTAMP, 'temporary/published/rejected'),
  ('存储类型', 'pets_storage_type', '0', 'admin', CURRENT_TIMESTAMP, 'local/oss'),
  ('投票状态', 'pets_vote_status', '0', 'admin', CURRENT_TIMESTAMP, 'open/closed/cancelled'),
  ('消息类型', 'pets_message_type', '0', 'admin', CURRENT_TIMESTAMP, 'interaction/service/system'),
  ('机审状态', 'pets_audit_machine_status', '0', 'admin', CURRENT_TIMESTAMP, 'pending/passed/rejected/error'),
  ('人工审核状态', 'pets_audit_human_status', '0', 'admin', CURRENT_TIMESTAMP, 'pending/approved/rejected'),
  ('审核目标', 'pets_review_target_type', '0', 'admin', CURRENT_TIMESTAMP, 'post/vote/image/profile'),
  ('举报状态', 'pets_report_status', '0', 'admin', CURRENT_TIMESTAMP, 'pending/accepted/rejected'),
  ('形象渲染状态', 'pets_avatar_render_status', '0', 'admin', CURRENT_TIMESTAMP, 'draft/processing/ready/failed'),
  ('媒体清理状态', 'pets_cleanup_status', '0', 'admin', CURRENT_TIMESTAMP, 'pending/done/failed')
ON DUPLICATE KEY UPDATE
  dict_name = VALUES(dict_name),
  status = VALUES(status),
  remark = VALUES(remark);

DELETE FROM sys_dict_data
WHERE dict_type LIKE 'pets_%';

INSERT INTO sys_dict_data
  (dict_sort, dict_label, dict_value, dict_type, is_default, status, create_by, create_time)
VALUES
  (1, '猫', 'cat', 'pets_species', 'N', '0', 'admin', CURRENT_TIMESTAMP),
  (2, '狗', 'dog', 'pets_species', 'Y', '0', 'admin', CURRENT_TIMESTAMP),
  (3, '其他', 'other', 'pets_species', 'N', '0', 'admin', CURRENT_TIMESTAMP),
  (1, '公', 'male', 'pets_gender', 'N', '0', 'admin', CURRENT_TIMESTAMP),
  (2, '母', 'female', 'pets_gender', 'N', '0', 'admin', CURRENT_TIMESTAMP),
  (3, '未知', 'unknown', 'pets_gender', 'Y', '0', 'admin', CURRENT_TIMESTAMP),
  (1, '公开', 'public', 'pets_visibility', 'Y', '0', 'admin', CURRENT_TIMESTAMP),
  (2, '私有', 'private', 'pets_visibility', 'N', '0', 'admin', CURRENT_TIMESTAMP),
  (1, '正常', 'normal', 'pets_pet_status', 'Y', '0', 'admin', CURRENT_TIMESTAMP),
  (2, '禁用', 'disabled', 'pets_pet_status', 'N', '0', 'admin', CURRENT_TIMESTAMP),
  (1, '疫苗', 'vaccine', 'pets_care_type', 'Y', '0', 'admin', CURRENT_TIMESTAMP),
  (2, '驱虫', 'deworm', 'pets_care_type', 'N', '0', 'admin', CURRENT_TIMESTAMP),
  (1, '晒图', 'image', 'pets_card_type', 'Y', '0', 'admin', CURRENT_TIMESTAMP),
  (2, '投票', 'vote', 'pets_card_type', 'N', '0', 'admin', CURRENT_TIMESTAMP),
  (1, '待审核', 'pending', 'pets_review_status', 'Y', '0', 'admin', CURRENT_TIMESTAMP),
  (2, '草稿', 'draft', 'pets_review_status', 'N', '0', 'admin', CURRENT_TIMESTAMP),
  (3, '已发布', 'published', 'pets_review_status', 'N', '0', 'admin', CURRENT_TIMESTAMP),
  (4, '已驳回/已下架', 'rejected', 'pets_review_status', 'N', '0', 'admin', CURRENT_TIMESTAMP),
  (1, '临时', 'temporary', 'pets_media_status', 'Y', '0', 'admin', CURRENT_TIMESTAMP),
  (2, '已发布', 'published', 'pets_media_status', 'N', '0', 'admin', CURRENT_TIMESTAMP),
  (3, '已拒绝', 'rejected', 'pets_media_status', 'N', '0', 'admin', CURRENT_TIMESTAMP),
  (1, '本地', 'local', 'pets_storage_type', 'Y', '0', 'admin', CURRENT_TIMESTAMP),
  (2, 'OSS', 'oss', 'pets_storage_type', 'N', '0', 'admin', CURRENT_TIMESTAMP),
  (1, '进行中', 'open', 'pets_vote_status', 'Y', '0', 'admin', CURRENT_TIMESTAMP),
  (2, '已截止', 'closed', 'pets_vote_status', 'N', '0', 'admin', CURRENT_TIMESTAMP),
  (3, '已取消', 'cancelled', 'pets_vote_status', 'N', '0', 'admin', CURRENT_TIMESTAMP),
  (1, '互动', 'interaction', 'pets_message_type', 'Y', '0', 'admin', CURRENT_TIMESTAMP),
  (2, '服务', 'service', 'pets_message_type', 'N', '0', 'admin', CURRENT_TIMESTAMP),
  (3, '系统', 'system', 'pets_message_type', 'N', '0', 'admin', CURRENT_TIMESTAMP),
  (1, '待处理', 'pending', 'pets_audit_machine_status', 'Y', '0', 'admin', CURRENT_TIMESTAMP),
  (2, '通过', 'passed', 'pets_audit_machine_status', 'N', '0', 'admin', CURRENT_TIMESTAMP),
  (3, '拒绝', 'rejected', 'pets_audit_machine_status', 'N', '0', 'admin', CURRENT_TIMESTAMP),
  (4, '错误', 'error', 'pets_audit_machine_status', 'N', '0', 'admin', CURRENT_TIMESTAMP),
  (1, '待处理', 'pending', 'pets_audit_human_status', 'Y', '0', 'admin', CURRENT_TIMESTAMP),
  (2, '通过', 'approved', 'pets_audit_human_status', 'N', '0', 'admin', CURRENT_TIMESTAMP),
  (3, '驳回', 'rejected', 'pets_audit_human_status', 'N', '0', 'admin', CURRENT_TIMESTAMP),
  (1, '帖子', 'post', 'pets_review_target_type', 'Y', '0', 'admin', CURRENT_TIMESTAMP),
  (2, '投票', 'vote', 'pets_review_target_type', 'N', '0', 'admin', CURRENT_TIMESTAMP),
  (3, '图片', 'image', 'pets_review_target_type', 'N', '0', 'admin', CURRENT_TIMESTAMP),
  (4, '资料', 'profile', 'pets_review_target_type', 'N', '0', 'admin', CURRENT_TIMESTAMP),
  (1, '待处理', 'pending', 'pets_report_status', 'Y', '0', 'admin', CURRENT_TIMESTAMP),
  (2, '已受理', 'accepted', 'pets_report_status', 'N', '0', 'admin', CURRENT_TIMESTAMP),
  (3, '已驳回', 'rejected', 'pets_report_status', 'N', '0', 'admin', CURRENT_TIMESTAMP),
  (1, '草稿', 'draft', 'pets_avatar_render_status', 'N', '0', 'admin', CURRENT_TIMESTAMP),
  (2, '处理中', 'processing', 'pets_avatar_render_status', 'Y', '0', 'admin', CURRENT_TIMESTAMP),
  (3, '完成', 'ready', 'pets_avatar_render_status', 'N', '0', 'admin', CURRENT_TIMESTAMP),
  (4, '失败', 'failed', 'pets_avatar_render_status', 'N', '0', 'admin', CURRENT_TIMESTAMP),
  (1, '待清理', 'pending', 'pets_cleanup_status', 'Y', '0', 'admin', CURRENT_TIMESTAMP),
  (2, '完成', 'done', 'pets_cleanup_status', 'N', '0', 'admin', CURRENT_TIMESTAMP),
  (3, '失败', 'failed', 'pets_cleanup_status', 'N', '0', 'admin', CURRENT_TIMESTAMP);
