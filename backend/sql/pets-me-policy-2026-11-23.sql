-- Pets Me 协议规范（契约 v0.21 §5.41）。
-- 小程序：GET /api/v1/policies、GET /api/v1/policies/{keyword}（匿名可读）
-- 管理端：/pet-admin/policies/*（pets:policy:*），菜单 21047-21050
-- 全新库由 sql/pets-me-community.sql 建表、sql/pets-me-community-menus.sql 建菜单；
-- 本脚本供存量库执行，可重复执行（建表与菜单均为幂等写入）。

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

-- 首期固定三条。正文为待产品提供的占位段落，正式文案由产品在管理端替换。
INSERT IGNORE INTO `pm_policy` (
  `keyword`, `title`, `content`, `enabled`, `sort_order`, `remark`,
  `created_by`, `updated_by`, `created_at`, `updated_at`
) VALUES
  ('privacy', 'PetsMe用户隐私协议',
   '<p>本协议为 Pets Me 用户隐私协议的正式文本占位，运营需在管理端「协议配置」中替换为产品提供的正式条款。</p><p>在此之前，本页面仅用于验证协议入口与富文本渲染链路。</p>',
   1, 0, '首期固定协议，必须保持启用且不可删除', NULL, NULL, CURRENT_TIMESTAMP(3), CURRENT_TIMESTAMP(3)),
  ('community-guidelines', '社区内容规范',
   '<p>本规范为 Pets Me 社区内容规范的正式文本占位，运营需在管理端「协议配置」中替换为产品提供的正式条款。</p><p>在此之前，本页面仅用于验证协议入口与富文本渲染链路。</p>',
   1, 1, '首期固定协议，可改标题、正文、排序与启用状态', NULL, NULL, CURRENT_TIMESTAMP(3), CURRENT_TIMESTAMP(3)),
  ('disclaimer', '免责声明',
   '<p>本声明为 Pets Me 免责声明的正式文本占位，运营需在管理端「协议配置」中替换为产品提供的正式条款。</p><p>在此之前，本页面仅用于验证协议入口与富文本渲染链路。</p>',
   1, 2, '首期固定协议，可改标题、正文、排序与启用状态', NULL, NULL, CURRENT_TIMESTAMP(3), CURRENT_TIMESTAMP(3));

-- 管理端菜单：宠物社区 → 协议配置（21047）+ 按钮权限（21048-21050）。
INSERT INTO `sys_menu` (
  `menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`,
  `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`,
  `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`
) VALUES
  (21047, '协议配置', 21000, 13, 'policies', 'pets/policies/index', '', '',
   1, 0, 'C', '0', '0', 'pets:policy:list', 'documentation', 'admin',
   CURRENT_TIMESTAMP, '', NULL, '隐私协议、社区规范、免责声明等小程序协议'),
  (21048, '协议新增', 21047, 1, '', '', '', '', 1, 0, 'F', '0', '0',
   'pets:policy:add', '#', 'admin', CURRENT_TIMESTAMP, '', NULL, ''),
  (21049, '协议修改', 21047, 2, '', '', '', '', 1, 0, 'F', '0', '0',
   'pets:policy:edit', '#', 'admin', CURRENT_TIMESTAMP, '', NULL, ''),
  (21050, '协议删除', 21047, 3, '', '', '', '', 1, 0, 'F', '0', '0',
   'pets:policy:remove', '#', 'admin', CURRENT_TIMESTAMP, '', NULL, '')
ON DUPLICATE KEY UPDATE
  menu_name = VALUES(menu_name),
  visible = VALUES(visible),
  parent_id = VALUES(parent_id),
  order_num = VALUES(order_num),
  path = VALUES(path),
  component = VALUES(component),
  perms = VALUES(perms),
  status = VALUES(status),
  remark = VALUES(remark);

INSERT IGNORE INTO `sys_role_menu`(role_id, menu_id)
SELECT 2, menu_id
FROM sys_menu
WHERE menu_id BETWEEN 21047 AND 21050;
