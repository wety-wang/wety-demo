-- ---------------------------------------------------------------------------
-- 回滚脚本 (v8)：移除 operation_audit_log.fail_reason 字段
-- ---------------------------------------------------------------------------

SET @col_cnt = (
    SELECT COUNT(*)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'operation_audit_log'
      AND COLUMN_NAME = 'fail_reason'
);
SET @ddl = IF(
    @col_cnt > 0,
    'ALTER TABLE `operation_audit_log` DROP COLUMN `fail_reason`',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
