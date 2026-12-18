-- ---------------------------------------------------------------------------
-- 回滚脚本 (v4)：恢复 5 组强业务状态字典并移除 sys_job_group 字典
-- ---------------------------------------------------------------------------

DELETE FROM `sys_dict_item`
WHERE `dict_type` = 'sys_job_group';

DELETE FROM `sys_dict_type`
WHERE `dict_type` = 'sys_job_group';

UPDATE `sys_dict_type`
SET `deleted` = 0
WHERE `code` IN (
    'dt-sys-common-status',
    'dt-sys-account-disabled',
    'dt-sys-data-scope',
    'dt-sys-notice-status',
    'dt-sys-job-status'
);

UPDATE `sys_dict_item`
SET `deleted` = 0
WHERE `code` IN (
    'di-common-status-1',
    'di-common-status-0',
    'di-account-disabled-0',
    'di-account-disabled-1',
    'di-data-scope-1',
    'di-data-scope-2',
    'di-data-scope-3',
    'di-data-scope-4',
    'di-data-scope-5',
    'di-notice-status-0',
    'di-notice-status-1',
    'di-notice-status-2',
    'di-job-status-1',
    'di-job-status-0'
);
