-- Pets Me 页面配置新增「点击跳转方式 + 跳转路径」（契约 v0.23）。
-- 适用已执行 sql/pets-me-community.sql（v3.0）或 sql/pets-me-page-assets-2026-11-20.sql 的现有业务库；
-- 全新库直接执行新版主脚本即可，本脚本只对存量库执行一次。
--
-- jump_type：
--   none    不跳转，纯展示（默认值，存量配置升级后行为不变）
--   page    打开小程序普通页面，jump_path 形如 /packages/community/pages/post-detail/index?id=1
--   tab     切换 tabBar 页面，jump_path 形如 /pages/community/index（必须用 wx.switchTab）
--   webview 打开网页，jump_path 为 http(s) 地址，由小程序 webview 页承载
--   copy    复制文本（如微信号、口令），jump_path 即被复制的文案

ALTER TABLE `pm_page_assets`
  ADD COLUMN `jump_type` VARCHAR(16) NOT NULL DEFAULT 'none'
    COMMENT '点击跳转方式：none|page|tab|webview|copy' AFTER `enabled`,
  ADD COLUMN `jump_path` VARCHAR(512) NOT NULL DEFAULT ''
    COMMENT '点击跳转目标：page/tab 为站内页面路径，webview 为 http(s) 地址，copy 为复制文本' AFTER `jump_type`;

ALTER TABLE `pm_page_assets`
  ADD CONSTRAINT `ck_page_assets_jump_type`
  CHECK (`jump_type` IN ('none', 'page', 'tab', 'webview', 'copy'));

ALTER TABLE `pm_page_assets`
  COMMENT = '页面图片配置（分享图、Banner 等按 key 取图，可带点击跳转）';
