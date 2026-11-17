-- 在 RuoYi 管理库（包含 sys_menu）执行。

INSERT INTO sys_menu (
  menu_id, menu_name, parent_id, order_num, path, component, query, route_name,
  is_frame, is_cache, menu_type, visible, status, perms, icon, create_by,
  create_time, update_by, update_time, remark
) VALUES
  (21000, '宠物社区', 0, 5, 'pets-community', NULL, '', '',
   1, 0, 'M', '0', '0', '', 'guide', 'admin', CURRENT_TIMESTAMP, '', NULL, '宠物社区管理目录'),
  (21001, '社区数据', 21000, 1, 'data', 'pets/community/index', '', '',
   1, 0, 'C', '0', '0', 'pets:community:list', 'list', 'admin', CURRENT_TIMESTAMP, '', NULL, '社区数据统一管理'),
  (21002, '内容审核', 21000, 2, 'audit', 'pets/community/index', '', '',
   1, 0, 'C', '0', '0', 'pets:audit:list', 'validCode', 'admin', CURRENT_TIMESTAMP, '', NULL, '内容审核队列'),
  (21003, '举报处理', 21000, 3, 'reports', 'pets/community/index', '', '',
   1, 0, 'C', '0', '0', 'pets:report:list', 'message', 'admin', CURRENT_TIMESTAMP, '', NULL, '举报处理'),
  (21010, '宠物查询', 21001, 1, '', '', '', '', 1, 0, 'F', '0', '0',
   'pets:pet:list', '#', 'admin', CURRENT_TIMESTAMP, '', NULL, ''),
  (21011, '宠物编辑', 21001, 2, '', '', '', '', 1, 0, 'F', '0', '0',
   'pets:pet:edit', '#', 'admin', CURRENT_TIMESTAMP, '', NULL, ''),
  (21012, '帖子查询', 21001, 3, '', '', '', '', 1, 0, 'F', '0', '0',
   'pets:post:list', '#', 'admin', CURRENT_TIMESTAMP, '', NULL, ''),
  (21013, '帖子编辑', 21001, 4, '', '', '', '', 1, 0, 'F', '0', '0',
   'pets:post:edit', '#', 'admin', CURRENT_TIMESTAMP, '', NULL, ''),
  (21014, '投票查询', 21001, 5, '', '', '', '', 1, 0, 'F', '0', '0',
   'pets:vote:list', '#', 'admin', CURRENT_TIMESTAMP, '', NULL, ''),
  (21015, '消息查询', 21001, 6, '', '', '', '', 1, 0, 'F', '0', '0',
   'pets:message:list', '#', 'admin', CURRENT_TIMESTAMP, '', NULL, ''),
  (21016, '审核操作', 21002, 1, '', '', '', '', 1, 0, 'F', '0', '0',
   'pets:audit:edit', '#', 'admin', CURRENT_TIMESTAMP, '', NULL, ''),
  (21017, '举报处理', 21003, 1, '', '', '', '', 1, 0, 'F', '0', '0',
   'pets:report:edit', '#', 'admin', CURRENT_TIMESTAMP, '', NULL, ''),
  (21018, '媒体清理', 21000, 4, 'cleanup', 'pets/community/index', '', '',
   1, 0, 'C', '0', '0', 'pets:mediaCleanup:list', 'delete', 'admin',
   CURRENT_TIMESTAMP, '', NULL, '媒体清理任务'),
  (21020, '数据查询', 21001, 10, '', '', '', '', 1, 0, 'F', '0', '0',
   'pets:data:list', '#', 'admin', CURRENT_TIMESTAMP, '', NULL, '通用数据查询'),
  (21021, '数据新增', 21001, 11, '', '', '', '', 1, 0, 'F', '0', '0',
   'pets:data:add', '#', 'admin', CURRENT_TIMESTAMP, '', NULL, '通用数据新增'),
  (21022, '数据修改', 21001, 12, '', '', '', '', 1, 0, 'F', '0', '0',
   'pets:data:edit', '#', 'admin', CURRENT_TIMESTAMP, '', NULL, '通用数据修改'),
  (21023, '数据删除', 21001, 13, '', '', '', '', 1, 0, 'F', '0', '0',
   'pets:data:remove', '#', 'admin', CURRENT_TIMESTAMP, '', NULL, '通用数据删除')
ON DUPLICATE KEY UPDATE
  menu_name = VALUES(menu_name),
  parent_id = VALUES(parent_id),
  order_num = VALUES(order_num),
  path = VALUES(path),
  component = VALUES(component),
  perms = VALUES(perms),
  status = VALUES(status),
  remark = VALUES(remark);

INSERT IGNORE INTO sys_role_menu(role_id, menu_id)
SELECT 2, menu_id
FROM sys_menu
WHERE menu_id BETWEEN 21000 AND 21099;
