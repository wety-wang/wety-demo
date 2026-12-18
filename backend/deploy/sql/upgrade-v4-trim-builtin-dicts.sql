-- ---------------------------------------------------------------------------
-- 增量升级脚本 (v4)：收敛数据字典范围，移除强业务状态枚举并补充纯分类字典
-- 说明：
--   1. 软删除 5 组强业务逻辑状态/权限字典（sys_common_status / sys_account_disabled /
--      sys_data_scope / sys_notice_status / sys_job_status）及其字典项；
--   2. 保留 sys_notice_type（通知类型），并新增 sys_job_group（定时任务分组）纯分类字典。
-- ---------------------------------------------------------------------------

-- 1. 软删除强业务状态字典项与字典类型（幂等）
UPDATE `sys_dict_item`
SET `deleted` = 1
WHERE `deleted` = 0
  AND `dict_type` IN (
    'sys_common_status',
    'sys_account_disabled',
    'sys_data_scope',
    'sys_notice_status',
    'sys_job_status'
  );

UPDATE `sys_dict_type`
SET `deleted` = 1
WHERE `deleted` = 0
  AND `dict_type` IN (
    'sys_common_status',
    'sys_account_disabled',
    'sys_data_scope',
    'sys_notice_status',
    'sys_job_status'
  );

-- 2. 新增定时任务分组纯分类字典（幂等）
INSERT INTO `sys_dict_type` (`code`, `dict_type`, `dict_name`, `status`, `remark`, `deleted`)
SELECT 'dt-sys-job-group', 'sys_job_group', '定时任务分组', 1, '定时任务归属分组分类', 0
FROM DUAL
WHERE NOT EXISTS (
    SELECT 1 FROM `sys_dict_type` WHERE `code` = 'dt-sys-job-group' OR (`dict_type` = 'sys_job_group' AND `deleted` = 0)
);

INSERT INTO `sys_dict_item` (`code`, `dict_type`, `item_label`, `item_value`, `sort_order`, `status`, `tag_type`, `remark`, `deleted`)
SELECT 'di-job-group-system', 'sys_job_group', '系统任务', 'SYSTEM', 1, 1, 'info', '系统内置运维任务分组', 0
FROM DUAL
WHERE NOT EXISTS (
    SELECT 1 FROM `sys_dict_item` WHERE `code` = 'di-job-group-system' OR (`dict_type` = 'sys_job_group' AND `item_value` = 'SYSTEM' AND `deleted` = 0)
);

INSERT INTO `sys_dict_item` (`code`, `dict_type`, `item_label`, `item_value`, `sort_order`, `status`, `tag_type`, `remark`, `deleted`)
SELECT 'di-job-group-default', 'sys_job_group', '默认分组', 'DEFAULT', 2, 1, 'default', '通用业务定时任务分组', 0
FROM DUAL
WHERE NOT EXISTS (
    SELECT 1 FROM `sys_dict_item` WHERE `code` = 'di-job-group-default' OR (`dict_type` = 'sys_job_group' AND `item_value` = 'DEFAULT' AND `deleted` = 0)
);
