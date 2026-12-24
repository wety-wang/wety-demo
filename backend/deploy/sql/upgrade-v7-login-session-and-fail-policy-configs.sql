-- ---------------------------------------------------------------------------
-- 增量升级脚本 V7：登录会话与失败锁定策略系统参数
-- 与 Flyway 迁移脚本 V7__login_session_and_fail_policy_configs.sql 保持一致
-- ---------------------------------------------------------------------------

INSERT INTO `sys_config` (`code`, `config_key`, `config_name`, `config_value`, `config_type`, `built_in`, `remark`, `deleted`)
SELECT 'cfg-sys-session-timeout', 'sys.session.timeoutMinutes', '会话超时时间（分钟）', '30', 'NUMBER', 1, '登录会话无操作超时时间（单位：分钟，范围：1~10080）', 0
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `sys_config` WHERE `code` = 'cfg-sys-session-timeout' OR (`config_key` = 'sys.session.timeoutMinutes' AND `deleted` = 0));

INSERT INTO `sys_config` (`code`, `config_key`, `config_name`, `config_value`, `config_type`, `built_in`, `remark`, `deleted`)
SELECT 'cfg-sys-session-concurrent', 'sys.session.allowConcurrent', '允许多端并发登录', 'false', 'BOOLEAN', 1, '是否允许同一账号多端并发登录：true-允许并发，false-单端互踢', 0
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `sys_config` WHERE `code` = 'cfg-sys-session-concurrent' OR (`config_key` = 'sys.session.allowConcurrent' AND `deleted` = 0));

INSERT INTO `sys_config` (`code`, `config_key`, `config_name`, `config_value`, `config_type`, `built_in`, `remark`, `deleted`)
SELECT 'cfg-sys-login-fail-max', 'sys.login.failMaxAttempts', '登录失败最大尝试次数', '5', 'NUMBER', 1, '连续登录失败达到该次数后触发账号锁定（范围：1~100）', 0
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `sys_config` WHERE `code` = 'cfg-sys-login-fail-max' OR (`config_key` = 'sys.login.failMaxAttempts' AND `deleted` = 0));

INSERT INTO `sys_config` (`code`, `config_key`, `config_name`, `config_value`, `config_type`, `built_in`, `remark`, `deleted`)
SELECT 'cfg-sys-login-fail-lock', 'sys.login.failLockMinutes', '登录失败锁定时长（分钟）', '15', 'NUMBER', 1, '连续登录失败达到阈值后的锁定时长（单位：分钟，范围：1~1440）', 0
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `sys_config` WHERE `code` = 'cfg-sys-login-fail-lock' OR (`config_key` = 'sys.login.failLockMinutes' AND `deleted` = 0));
