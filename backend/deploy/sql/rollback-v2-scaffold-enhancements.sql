-- ---------------------------------------------------------------------------
-- 脚手架全栈能力增强回滚脚本 (v2 -> v1)
-- 警告：本脚本会删除 v2 新增的表与字段，执行前请先备份业务数据！
-- ---------------------------------------------------------------------------

DELETE FROM `sys_dict_item`
WHERE `code` IN (
    'di-notice-type-1', 'di-notice-type-2',
    'di-notice-status-0', 'di-notice-status-1', 'di-notice-status-2',
    'di-job-status-1', 'di-job-status-0'
);

DELETE FROM `sys_dict_type`
WHERE `code` IN ('dt-sys-notice-type', 'dt-sys-notice-status', 'dt-sys-job-status');

DROP TABLE IF EXISTS `sys_job_log`;
DROP TABLE IF EXISTS `sys_job`;
DROP TABLE IF EXISTS `sys_notice_read`;
DROP TABLE IF EXISTS `sys_notice`;

ALTER TABLE `general_resource`
    DROP INDEX `idx_general_resource_deleted_time`,
    DROP COLUMN `deleted`,
    DROP COLUMN `create_user`,
    DROP COLUMN `extension`,
    DROP COLUMN `content_type`,
    DROP COLUMN `file_size`,
    DROP COLUMN `object_key`,
    DROP COLUMN `bucket_name`,
    DROP COLUMN `storage_type`;

ALTER TABLE `account_session`
    DROP INDEX `uk_account_session_code`,
    DROP COLUMN `expire_time`,
    DROP COLUMN `login_time`,
    DROP COLUMN `os`,
    DROP COLUMN `browser`,
    DROP COLUMN `login_ip`,
    DROP COLUMN `user_name`,
    DROP COLUMN `login_name`,
    DROP COLUMN `code`;
