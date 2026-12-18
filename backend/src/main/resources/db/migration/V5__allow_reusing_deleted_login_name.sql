-- ---------------------------------------------------------------------------
-- 支持用户软删除后复用登录名迁移脚本 (V5)
-- 说明：
--   1. 移除 account.uk_login_name 跨软删除物理唯一索引，保留普通索引 idx_account_login_name；
--   2. 新增虚拟生成列 active_login_name（deleted=0 时等于 login_name，deleted=1 时为 NULL），
--      并建立唯一索引 uk_account_active_login_name，利用 MySQL 唯一索引允许多个 NULL 的特性，
--      在保证未删除账号登录名并发物理唯一的同时允许软删除后复用登录名。
-- ---------------------------------------------------------------------------

-- 1. 移除 account.uk_login_name 唯一索引（若存在）
SET @uk_cnt = (SELECT COUNT(*) FROM information_schema.STATISTICS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'account' AND INDEX_NAME = 'uk_login_name');
SET @ddl = IF(@uk_cnt > 0,
    'ALTER TABLE `account` DROP INDEX `uk_login_name`',
    'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 2. 新增普通索引 idx_account_login_name（若不存在）
SET @idx_cnt = (SELECT COUNT(*) FROM information_schema.STATISTICS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'account' AND INDEX_NAME = 'idx_account_login_name');
SET @ddl = IF(@idx_cnt = 0,
    'ALTER TABLE `account` ADD INDEX `idx_account_login_name` (`login_name`) USING BTREE',
    'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 3. 新增虚拟生成列 active_login_name（若不存在）
SET @col_cnt = (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'account' AND COLUMN_NAME = 'active_login_name');
SET @ddl = IF(@col_cnt = 0,
    'ALTER TABLE `account` ADD COLUMN `active_login_name` varchar(255) GENERATED ALWAYS AS (IF(`deleted` = 0, `login_name`, NULL)) VIRTUAL COMMENT ''未删除账号唯一登录名（用于支持软删除后登录名复用）'' AFTER `login_name`',
    'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 4. 为 active_login_name 建立唯一索引 uk_account_active_login_name（若不存在）
SET @active_uk_cnt = (SELECT COUNT(*) FROM information_schema.STATISTICS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'account' AND INDEX_NAME = 'uk_account_active_login_name');
SET @ddl = IF(@active_uk_cnt = 0,
    'ALTER TABLE `account` ADD UNIQUE INDEX `uk_account_active_login_name` (`active_login_name`) USING BTREE',
    'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
