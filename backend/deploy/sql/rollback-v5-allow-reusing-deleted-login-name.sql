-- ---------------------------------------------------------------------------
-- 回滚脚本 (v5)：移除 active_login_name 虚拟列并恢复 account.uk_login_name 唯一索引
-- 注意：若回滚前已存在复用同登录名的已删除与未删除记录，将自动为历史重名记录追加 #del_<id> 后缀。
-- ---------------------------------------------------------------------------

-- 1. 为同名冲突的历史软删除记录追加 #del_<id> 后缀，保留未删除记录（或最新记录）原登录名
UPDATE `account` a
INNER JOIN (
    SELECT `id`
    FROM (
        SELECT `id`,
               ROW_NUMBER() OVER (PARTITION BY `login_name` ORDER BY `deleted` ASC, `id` DESC) AS rn
        FROM `account`
        WHERE `login_name` IS NOT NULL
    ) ranked
    WHERE ranked.rn > 1
) dup ON a.`id` = dup.`id`
SET a.`login_name` = CONCAT(LEFT(a.`login_name`, 220), '#del_', a.`id`);

-- 2. 移除 uk_account_active_login_name 唯一索引（若存在）
SET @active_uk_cnt = (SELECT COUNT(*) FROM information_schema.STATISTICS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'account' AND INDEX_NAME = 'uk_account_active_login_name');
SET @ddl = IF(@active_uk_cnt > 0,
    'ALTER TABLE `account` DROP INDEX `uk_account_active_login_name`',
    'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 3. 移除 active_login_name 虚拟生成列（若存在）
SET @col_cnt = (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'account' AND COLUMN_NAME = 'active_login_name');
SET @ddl = IF(@col_cnt > 0,
    'ALTER TABLE `account` DROP COLUMN `active_login_name`',
    'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 4. 移除普通索引 idx_account_login_name（若存在）
SET @idx_cnt = (SELECT COUNT(*) FROM information_schema.STATISTICS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'account' AND INDEX_NAME = 'idx_account_login_name');
SET @ddl = IF(@idx_cnt > 0,
    'ALTER TABLE `account` DROP INDEX `idx_account_login_name`',
    'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 5. 恢复 uk_login_name 唯一索引（若不存在）
SET @uk_cnt = (SELECT COUNT(*) FROM information_schema.STATISTICS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'account' AND INDEX_NAME = 'uk_login_name');
SET @ddl = IF(@uk_cnt = 0,
    'ALTER TABLE `account` ADD UNIQUE INDEX `uk_login_name` (`login_name`) USING BTREE',
    'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
