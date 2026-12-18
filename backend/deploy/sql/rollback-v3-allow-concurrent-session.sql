-- ---------------------------------------------------------------------------
-- 回滚脚本 (v3)：恢复 account_session.account_code 唯一索引并移除内置孤儿文件清理任务
-- 注意：恢复唯一索引前会自动保留每个账号最新一条会话，删除多余历史会话
-- ---------------------------------------------------------------------------

DELETE s1 FROM `account_session` s1
INNER JOIN `account_session` s2
    ON s1.account_code = s2.account_code AND s1.id < s2.id;

SET @idx_cnt = (SELECT COUNT(*) FROM information_schema.STATISTICS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'account_session' AND INDEX_NAME = 'idx_account_session_account_code');
SET @ddl = IF(@idx_cnt > 0,
    'ALTER TABLE `account_session` DROP INDEX `idx_account_session_account_code`',
    'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @uk_cnt = (SELECT COUNT(*) FROM information_schema.STATISTICS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'account_session' AND INDEX_NAME = 'uk_account_code');
SET @ddl = IF(@uk_cnt = 0,
    'ALTER TABLE `account_session` ADD UNIQUE INDEX `uk_account_code` (`account_code`) USING BTREE',
    'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

DELETE FROM `sys_job` WHERE `code` = 'job-clean-orphan-files';
