-- ---------------------------------------------------------------------------
-- 登录地点离线审计与登录 IP 黑白名单参数迁移脚本 (V6)
-- 说明：
--   1. login_audit_log 新增 login_location 字段，记录基于客户端 IP 离线解析的归属地；
--   2. sys_config 补充内置安全参数 security.ip.whitelist 与 security.ip.blacklist。
-- ---------------------------------------------------------------------------

-- 1. login_audit_log 增加 login_location 列（若不存在）
SET @col_cnt = (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'login_audit_log' AND COLUMN_NAME = 'login_location');
SET @ddl = IF(@col_cnt = 0,
    'ALTER TABLE `login_audit_log` ADD COLUMN `login_location` varchar(128) DEFAULT NULL COMMENT ''登录地点（基于客户端IP离线解析）'' AFTER `client_ip`',
    'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 2. 补充内置安全 IP 黑白名单参数（幂等写入）
INSERT INTO `sys_config` (`code`, `config_key`, `config_name`, `config_value`, `config_type`, `built_in`, `remark`, `deleted`)
SELECT 'cfg-sys-ip-whitelist', 'security.ip.whitelist', '登录IP白名单', '', 'STRING', 1, '允许登录的客户端IP或CIDR网段（英文逗号分隔，留空表示不启用白名单限制）', 0
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `sys_config` WHERE `config_key` = 'security.ip.whitelist' AND `deleted` = 0);

INSERT INTO `sys_config` (`code`, `config_key`, `config_name`, `config_value`, `config_type`, `built_in`, `remark`, `deleted`)
SELECT 'cfg-sys-ip-blacklist', 'security.ip.blacklist', '登录IP黑名单', '', 'STRING', 1, '禁止登录的客户端IP或CIDR网段（英文逗号分隔，优先级高于白名单）', 0
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `sys_config` WHERE `config_key` = 'security.ip.blacklist' AND `deleted` = 0);
