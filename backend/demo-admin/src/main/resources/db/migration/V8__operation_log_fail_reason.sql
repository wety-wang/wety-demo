-- ---------------------------------------------------------------------------
-- 操作审计日志失败原因字段迁移脚本 (V8)
-- 说明：
--   1. operation_audit_log 新增 fail_reason 字段，记录操作失败时的异常原因；
--   2. 幂等执行，避免重复执行报错。
-- ---------------------------------------------------------------------------

SET @col_cnt = (
    SELECT COUNT(*)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'operation_audit_log'
      AND COLUMN_NAME = 'fail_reason'
);
SET @ddl = IF(
    @col_cnt = 0,
    'ALTER TABLE `operation_audit_log` ADD COLUMN `fail_reason` varchar(1000) DEFAULT NULL COMMENT ''失败原因'' AFTER `result`',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
