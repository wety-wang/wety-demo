-- ---------------------------------------------------------------------------
-- 回滚脚本 (v7)：移除登录会话与失败锁定策略 4 项内置系统参数
-- ---------------------------------------------------------------------------

DELETE FROM `sys_config`
WHERE `code` IN (
    'cfg-sys-session-timeout',
    'cfg-sys-session-concurrent',
    'cfg-sys-login-fail-max',
    'cfg-sys-login-fail-lock'
);
