-- ---------------------------------------------------------------------------
-- 增量升级脚本 V8：操作审计日志新增失败原因字段
-- 与 Flyway 迁移脚本 V8__operation_log_fail_reason.sql 保持一致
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
