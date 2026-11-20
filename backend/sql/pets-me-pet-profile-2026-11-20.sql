-- Pets Me 个宠档案隐私与照片墙公开（契约 v0.15）。
-- 适用已执行 sql/pets-me-community.sql 的现有业务库；全新库直接执行新版主脚本即可。
-- 执行前请确认目标库，本脚本只做一次结构升级，重复执行会因列已存在而报错。

ALTER TABLE `pets`
  ADD COLUMN `neutered_visible` TINYINT(1) NOT NULL DEFAULT 0
    COMMENT '是否公开绝育状态；默认否' AFTER `neutered`,
  ADD COLUMN `wall_public` TINYINT(1) NOT NULL DEFAULT 1
    COMMENT '照片墙是否公开；默认是' AFTER `timeline_public`;
