-- Pets Me 健康记录类型扩展（契约 v0.16）。
-- 适用已执行 sql/pets-me-community.sql 和 sql/pets-me-community-dicts.sql 的现有业务库；
-- 全新库直接执行新版主脚本和字典脚本即可。本脚本可重复执行。

ALTER TABLE `pet_care_records`
  DROP CHECK `ck_pet_care_type`,
  ADD CONSTRAINT `ck_pet_care_type` CHECK (
    `type` IN (
      'vaccine', 'deworm', 'neuter', 'checkup',
      'visit', 'grooming', 'medication', 'other-treatment'
    )
  );

ALTER TABLE `pet_timeline_events`
  DROP CHECK `ck_pet_timeline_source`,
  ADD CONSTRAINT `ck_pet_timeline_source` CHECK (
    (`origin` = 'manual' AND `care_type` IS NULL AND `source_care_record_id` IS NULL)
    OR
    (`origin` = 'care' AND `care_type` IN (
      'vaccine', 'deworm', 'neuter', 'checkup',
      'visit', 'grooming', 'medication', 'other-treatment'
    ) AND `source_care_record_id` IS NOT NULL)
  );

UPDATE `sys_dict_type`
SET `remark` = 'vaccine/deworm/neuter/checkup/visit/grooming/medication/other-treatment'
WHERE `dict_type` = 'pets_care_type';

UPDATE `sys_dict_data`
SET `dict_sort` = CASE `dict_value`
      WHEN 'vaccine' THEN 1
      WHEN 'deworm' THEN 2
      WHEN 'neuter' THEN 3
      WHEN 'checkup' THEN 4
      WHEN 'visit' THEN 5
      WHEN 'grooming' THEN 6
      WHEN 'medication' THEN 7
      WHEN 'other-treatment' THEN 8
    END,
    `dict_label` = CASE `dict_value`
      WHEN 'vaccine' THEN '疫苗'
      WHEN 'deworm' THEN '驱虫'
      WHEN 'neuter' THEN '绝育'
      WHEN 'checkup' THEN '体检'
      WHEN 'visit' THEN '就诊'
      WHEN 'grooming' THEN '洗护'
      WHEN 'medication' THEN '用药'
      WHEN 'other-treatment' THEN '其他治疗'
    END,
    `is_default` = IF(`dict_value` = 'vaccine', 'Y', 'N'),
    `status` = '0'
WHERE `dict_type` = 'pets_care_type'
  AND `dict_value` IN (
    'vaccine', 'deworm', 'neuter', 'checkup',
    'visit', 'grooming', 'medication', 'other-treatment'
  );

INSERT INTO `sys_dict_data`
  (`dict_sort`, `dict_label`, `dict_value`, `dict_type`,
   `is_default`, `status`, `create_by`, `create_time`)
SELECT `seed`.`dict_sort`, `seed`.`dict_label`, `seed`.`dict_value`,
       'pets_care_type', `seed`.`is_default`, '0', 'admin', CURRENT_TIMESTAMP
FROM (
  SELECT 1 AS `dict_sort`, '疫苗' AS `dict_label`, 'vaccine' AS `dict_value`, 'Y' AS `is_default`
  UNION ALL SELECT 2, '驱虫', 'deworm', 'N'
  UNION ALL SELECT 3, '绝育', 'neuter', 'N'
  UNION ALL SELECT 4, '体检', 'checkup', 'N'
  UNION ALL SELECT 5, '就诊', 'visit', 'N'
  UNION ALL SELECT 6, '洗护', 'grooming', 'N'
  UNION ALL SELECT 7, '用药', 'medication', 'N'
  UNION ALL SELECT 8, '其他治疗', 'other-treatment', 'N'
) AS `seed`
WHERE NOT EXISTS (
  SELECT 1
  FROM `sys_dict_data`
  WHERE `dict_type` = 'pets_care_type'
    AND `dict_value` = `seed`.`dict_value`
);
