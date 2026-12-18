-- ---------------------------------------------------------------------------
-- 支持多端并发登录与运维增强迁移脚本 (V3)
-- 说明：
--   1. 将 account_session.account_code 由唯一索引调整为普通索引，支持配置开启多端并发登录；
--   2. 幂等写入默认孤儿临时文件清理定时任务（默认暂停，按需启用）。
-- ---------------------------------------------------------------------------

-- 1. 移除 account_session.uk_account_code 唯一索引（若存在）
SET @uk_cnt = (SELECT COUNT(*) FROM information_schema.STATISTICS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'account_session' AND INDEX_NAME = 'uk_account_code');
SET @ddl = IF(@uk_cnt > 0,
    'ALTER TABLE `account_session` DROP INDEX `uk_account_code`',
    'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 2. 新增普通索引 idx_account_session_account_code（若不存在）
SET @idx_cnt = (SELECT COUNT(*) FROM information_schema.STATISTICS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'account_session' AND INDEX_NAME = 'idx_account_session_account_code');
SET @ddl = IF(@idx_cnt = 0,
    'ALTER TABLE `account_session` ADD INDEX `idx_account_session_account_code` (`account_code`) USING BTREE',
    'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 3. 内置孤儿临时文件清理定时任务（默认暂停，可在后台按需开启）
INSERT INTO `sys_job` (`code`, `job_name`, `job_group`, `bean_name`, `method_name`, `method_params`, `cron_expression`, `status`, `concurrent`, `remark`, `deleted`)
SELECT 'job-clean-orphan-files', '清理孤儿临时文件', 'SYSTEM', 'orphanFileCleanupJobTask', 'cleanOrphanFiles', '24', '0 30 3 * * ?', 0, 0, '清理超过指定小时数（默认24小时）未绑定业务归属的临时上传文件', 0
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `sys_job` WHERE `code` = 'job-clean-orphan-files');
