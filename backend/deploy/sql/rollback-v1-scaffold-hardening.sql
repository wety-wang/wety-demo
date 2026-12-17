-- ---------------------------------------------------------------------------
-- 底座安全加固与系统管理模块回滚脚本 (v1)
-- 对应升级脚本：upgrade-v1-scaffold-hardening.sql
-- 注意：执行前请确认已完成数据备份；本脚本默认仅回滚新增表与新增索引。
-- ---------------------------------------------------------------------------

-- 1. 删除新增系统管理表（请确认业务数据不再需要后执行）
DROP TABLE IF EXISTS `sys_config`;
DROP TABLE IF EXISTS `sys_dict_item`;
DROP TABLE IF EXISTS `sys_dict_type`;

-- 2. 删除 account_session 新增的 token 前缀索引
ALTER TABLE `account_session`
    DROP INDEX `idx_account_session_token`;

-- 3. 安全提示：operation_audit_log 字段缩容存在数据截断风险！
--    如历史记录中 query_string / user_agent / referer 已超过 255 字符，在严格 SQL 模式下
--    直接 MODIFY COLUMN 会报错或丢失数据。请先评估或清理超长记录后，再按需取消下方注释执行：
--
-- ALTER TABLE `operation_audit_log`
--     MODIFY COLUMN `query_string` varchar(255) DEFAULT NULL COMMENT 'Query字符串',
--     MODIFY COLUMN `user_agent`   varchar(255) DEFAULT NULL COMMENT 'User-Agent',
--     MODIFY COLUMN `referer`      varchar(255) DEFAULT NULL COMMENT 'Referer';
