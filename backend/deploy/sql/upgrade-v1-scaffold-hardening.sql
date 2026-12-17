-- ---------------------------------------------------------------------------
-- 底座安全加固与系统管理模块增量升级脚本 (v1)
-- 适用版本：在初始建库脚本 init-db.sql 基础上升级至底座加固基线
-- 说明：
--   1. 扩宽 operation_audit_log 请求元数据字段长度，防止超长 UA/Query/Referer 截断；
--   2. 为 account_session.token 增加前缀索引，优化 Bearer Token 鉴权查询；
--   3. 新增 sys_dict_type、sys_dict_item、sys_config 三张系统管理表；
--   4. 幂等写入默认数据字典与系统内置参数种子数据。
-- ---------------------------------------------------------------------------

-- 1. 扩宽操作审计日志请求元数据字段长度
ALTER TABLE `operation_audit_log`
    MODIFY COLUMN `query_string` varchar(2048) DEFAULT NULL COMMENT 'Query字符串',
    MODIFY COLUMN `user_agent`   varchar(2048) DEFAULT NULL COMMENT 'User-Agent',
    MODIFY COLUMN `referer`      varchar(1024) DEFAULT NULL COMMENT 'Referer';

-- 2. 为 account_session 的 token 增加前缀普通索引（若已存在同名索引请先确认）
ALTER TABLE `account_session`
    ADD INDEX `idx_account_session_token` (`token`(64)) USING BTREE;

-- 3. 新增数据字典类型表
CREATE TABLE IF NOT EXISTS `sys_dict_type`
(
    `id`          bigint(20)   NOT NULL AUTO_INCREMENT COMMENT '数据库主键',
    `code`        varchar(40)  NOT NULL COMMENT '业务唯一标识',
    `dict_type`   varchar(64)  NOT NULL COMMENT '字典类型编码',
    `dict_name`   varchar(100) NOT NULL COMMENT '字典类型名称',
    `status`      tinyint(1)   NOT NULL DEFAULT 1 COMMENT '状态：1-启用，0-停用',
    `remark`      varchar(500)          DEFAULT NULL COMMENT '备注',
    `create_user` varchar(40)           DEFAULT NULL COMMENT '创建人业务编码',
    `update_user` varchar(40)           DEFAULT NULL COMMENT '更新人业务编码',
    `create_time` datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted`     tinyint(1)   NOT NULL DEFAULT 0 COMMENT '是否删除：0-否，1-是',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_sys_dict_type_code` (`code`) USING BTREE,
    KEY `idx_sys_dict_type_type` (`dict_type`) USING BTREE,
    KEY `idx_sys_dict_type_deleted_status` (`deleted`, `status`) USING BTREE
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_general_ci COMMENT ='数据字典类型表';

-- 4. 新增数据字典项表
CREATE TABLE IF NOT EXISTS `sys_dict_item`
(
    `id`          bigint(20)   NOT NULL AUTO_INCREMENT COMMENT '数据库主键',
    `code`        varchar(40)  NOT NULL COMMENT '业务唯一标识',
    `dict_type`   varchar(64)  NOT NULL COMMENT '所属字典类型编码',
    `item_label`  varchar(100) NOT NULL COMMENT '字典项展示标签',
    `item_value`  varchar(100) NOT NULL COMMENT '字典项值',
    `sort_order`  int(11)      NOT NULL DEFAULT 0 COMMENT '排序号，升序排列',
    `status`      tinyint(1)   NOT NULL DEFAULT 1 COMMENT '状态：1-启用，0-停用',
    `tag_type`    varchar(32)           DEFAULT NULL COMMENT '前端标签样式（success/warning/error/info/default）',
    `remark`      varchar(500)          DEFAULT NULL COMMENT '备注',
    `create_user` varchar(40)           DEFAULT NULL COMMENT '创建人业务编码',
    `update_user` varchar(40)           DEFAULT NULL COMMENT '更新人业务编码',
    `create_time` datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted`     tinyint(1)   NOT NULL DEFAULT 0 COMMENT '是否删除：0-否，1-是',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_sys_dict_item_code` (`code`) USING BTREE,
    KEY `idx_sys_dict_item_type_deleted` (`dict_type`, `deleted`) USING BTREE
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_general_ci COMMENT ='数据字典项表';

-- 5. 新增系统参数配置表
CREATE TABLE IF NOT EXISTS `sys_config`
(
    `id`           bigint(20)    NOT NULL AUTO_INCREMENT COMMENT '数据库主键',
    `code`         varchar(40)   NOT NULL COMMENT '业务唯一标识',
    `config_key`   varchar(100)  NOT NULL COMMENT '参数键名',
    `config_name`  varchar(100)  NOT NULL COMMENT '参数名称',
    `config_value` varchar(2000) NOT NULL COMMENT '参数键值',
    `config_type`  varchar(32)   NOT NULL DEFAULT 'STRING' COMMENT '参数类型：STRING/NUMBER/BOOLEAN/JSON',
    `built_in`     tinyint(1)    NOT NULL DEFAULT 0 COMMENT '是否系统内置：1-是（禁止删除），0-否',
    `remark`       varchar(500)           DEFAULT NULL COMMENT '备注',
    `create_user`  varchar(40)            DEFAULT NULL COMMENT '创建人业务编码',
    `update_user`  varchar(40)            DEFAULT NULL COMMENT '更新人业务编码',
    `create_time`  datetime      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`  datetime      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted`      tinyint(1)    NOT NULL DEFAULT 0 COMMENT '是否删除：0-否，1-是',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_sys_config_code` (`code`) USING BTREE,
    KEY `idx_sys_config_key_deleted` (`config_key`, `deleted`) USING BTREE
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_general_ci COMMENT ='系统参数配置表';

-- 6. 初始化默认字典类型种子数据（幂等）
INSERT INTO `sys_dict_type` (`code`, `dict_type`, `dict_name`, `status`, `remark`, `deleted`)
SELECT 'dt-sys-common-status', 'sys_common_status', '通用状态', 1, '通用启用/停用状态', 0
FROM DUAL
WHERE NOT EXISTS (
    SELECT 1 FROM `sys_dict_type` WHERE `code` = 'dt-sys-common-status' OR (`dict_type` = 'sys_common_status' AND `deleted` = 0)
);

INSERT INTO `sys_dict_type` (`code`, `dict_type`, `dict_name`, `status`, `remark`, `deleted`)
SELECT 'dt-sys-account-disabled', 'sys_account_disabled', '账号状态', 1, '账号正常/禁用状态', 0
FROM DUAL
WHERE NOT EXISTS (
    SELECT 1 FROM `sys_dict_type` WHERE `code` = 'dt-sys-account-disabled' OR (`dict_type` = 'sys_account_disabled' AND `deleted` = 0)
);

INSERT INTO `sys_dict_type` (`code`, `dict_type`, `dict_name`, `status`, `remark`, `deleted`)
SELECT 'dt-sys-data-scope', 'sys_data_scope', '数据权限范围', 1, '角色数据权限范围枚举', 0
FROM DUAL
WHERE NOT EXISTS (
    SELECT 1 FROM `sys_dict_type` WHERE `code` = 'dt-sys-data-scope' OR (`dict_type` = 'sys_data_scope' AND `deleted` = 0)
);

-- 7. 初始化默认字典项种子数据（幂等）
INSERT INTO `sys_dict_item` (`code`, `dict_type`, `item_label`, `item_value`, `sort_order`, `status`, `tag_type`, `remark`, `deleted`)
SELECT 'di-common-status-1', 'sys_common_status', '启用', '1', 1, 1, 'success', '启用状态', 0
FROM DUAL
WHERE NOT EXISTS (
    SELECT 1 FROM `sys_dict_item` WHERE `code` = 'di-common-status-1' OR (`dict_type` = 'sys_common_status' AND `item_value` = '1' AND `deleted` = 0)
);

INSERT INTO `sys_dict_item` (`code`, `dict_type`, `item_label`, `item_value`, `sort_order`, `status`, `tag_type`, `remark`, `deleted`)
SELECT 'di-common-status-0', 'sys_common_status', '停用', '0', 2, 1, 'error', '停用状态', 0
FROM DUAL
WHERE NOT EXISTS (
    SELECT 1 FROM `sys_dict_item` WHERE `code` = 'di-common-status-0' OR (`dict_type` = 'sys_common_status' AND `item_value` = '0' AND `deleted` = 0)
);

INSERT INTO `sys_dict_item` (`code`, `dict_type`, `item_label`, `item_value`, `sort_order`, `status`, `tag_type`, `remark`, `deleted`)
SELECT 'di-account-disabled-0', 'sys_account_disabled', '正常', '0', 1, 1, 'success', '账号正常', 0
FROM DUAL
WHERE NOT EXISTS (
    SELECT 1 FROM `sys_dict_item` WHERE `code` = 'di-account-disabled-0' OR (`dict_type` = 'sys_account_disabled' AND `item_value` = '0' AND `deleted` = 0)
);

INSERT INTO `sys_dict_item` (`code`, `dict_type`, `item_label`, `item_value`, `sort_order`, `status`, `tag_type`, `remark`, `deleted`)
SELECT 'di-account-disabled-1', 'sys_account_disabled', '禁用', '1', 2, 1, 'error', '账号已禁用', 0
FROM DUAL
WHERE NOT EXISTS (
    SELECT 1 FROM `sys_dict_item` WHERE `code` = 'di-account-disabled-1' OR (`dict_type` = 'sys_account_disabled' AND `item_value` = '1' AND `deleted` = 0)
);

INSERT INTO `sys_dict_item` (`code`, `dict_type`, `item_label`, `item_value`, `sort_order`, `status`, `tag_type`, `remark`, `deleted`)
SELECT 'di-data-scope-1', 'sys_data_scope', '全部数据权限', '1', 1, 1, 'info', '可查看全部数据', 0
FROM DUAL
WHERE NOT EXISTS (
    SELECT 1 FROM `sys_dict_item` WHERE `code` = 'di-data-scope-1' OR (`dict_type` = 'sys_data_scope' AND `item_value` = '1' AND `deleted` = 0)
);

INSERT INTO `sys_dict_item` (`code`, `dict_type`, `item_label`, `item_value`, `sort_order`, `status`, `tag_type`, `remark`, `deleted`)
SELECT 'di-data-scope-2', 'sys_data_scope', '自定义部门数据权限', '2', 2, 1, 'info', '按自定义部门范围查看数据', 0
FROM DUAL
WHERE NOT EXISTS (
    SELECT 1 FROM `sys_dict_item` WHERE `code` = 'di-data-scope-2' OR (`dict_type` = 'sys_data_scope' AND `item_value` = '2' AND `deleted` = 0)
);

INSERT INTO `sys_dict_item` (`code`, `dict_type`, `item_label`, `item_value`, `sort_order`, `status`, `tag_type`, `remark`, `deleted`)
SELECT 'di-data-scope-3', 'sys_data_scope', '本部门数据权限', '3', 3, 1, 'default', '仅查看本部门数据', 0
FROM DUAL
WHERE NOT EXISTS (
    SELECT 1 FROM `sys_dict_item` WHERE `code` = 'di-data-scope-3' OR (`dict_type` = 'sys_data_scope' AND `item_value` = '3' AND `deleted` = 0)
);

INSERT INTO `sys_dict_item` (`code`, `dict_type`, `item_label`, `item_value`, `sort_order`, `status`, `tag_type`, `remark`, `deleted`)
SELECT 'di-data-scope-4', 'sys_data_scope', '本部门及以下数据权限', '4', 4, 1, 'default', '查看本部门及子部门数据', 0
FROM DUAL
WHERE NOT EXISTS (
    SELECT 1 FROM `sys_dict_item` WHERE `code` = 'di-data-scope-4' OR (`dict_type` = 'sys_data_scope' AND `item_value` = '4' AND `deleted` = 0)
);

INSERT INTO `sys_dict_item` (`code`, `dict_type`, `item_label`, `item_value`, `sort_order`, `status`, `tag_type`, `remark`, `deleted`)
SELECT 'di-data-scope-5', 'sys_data_scope', '仅本人数据权限', '5', 5, 1, 'warning', '仅查看本人创建或归属数据', 0
FROM DUAL
WHERE NOT EXISTS (
    SELECT 1 FROM `sys_dict_item` WHERE `code` = 'di-data-scope-5' OR (`dict_type` = 'sys_data_scope' AND `item_value` = '5' AND `deleted` = 0)
);

-- 8. 初始化默认系统参数种子数据（幂等）
INSERT INTO `sys_config` (`code`, `config_key`, `config_name`, `config_value`, `config_type`, `built_in`, `remark`, `deleted`)
SELECT 'cfg-sys-site-name', 'sys.site.name', '系统名称', 'Wety Admin', 'STRING', 1, '系统展示名称', 0
FROM DUAL
WHERE NOT EXISTS (
    SELECT 1 FROM `sys_config` WHERE `code` = 'cfg-sys-site-name' OR (`config_key` = 'sys.site.name' AND `deleted` = 0)
);

INSERT INTO `sys_config` (`code`, `config_key`, `config_name`, `config_value`, `config_type`, `built_in`, `remark`, `deleted`)
SELECT 'cfg-sys-login-captcha', 'sys.login.captcha.enabled', '登录验证码开关', 'true', 'BOOLEAN', 1, '是否开启登录图形验证码校验', 0
FROM DUAL
WHERE NOT EXISTS (
    SELECT 1 FROM `sys_config` WHERE `code` = 'cfg-sys-login-captcha' OR (`config_key` = 'sys.login.captcha.enabled' AND `deleted` = 0)
);

INSERT INTO `sys_config` (`code`, `config_key`, `config_name`, `config_value`, `config_type`, `built_in`, `remark`, `deleted`)
SELECT 'cfg-sys-pwd-min-len', 'sys.password.minLength', '密码最小长度', '6', 'NUMBER', 1, '用户密码最小长度限制', 0
FROM DUAL
WHERE NOT EXISTS (
    SELECT 1 FROM `sys_config` WHERE `code` = 'cfg-sys-pwd-min-len' OR (`config_key` = 'sys.password.minLength' AND `deleted` = 0)
);
