-- author: wety

/*
 * 数据库初始化脚本
 */
-- TODO 修改数据库名
USE `wety_demo`;

-- --------------------------------------部门信息表--------------------------------------
DROP TABLE IF EXISTS `dept`;
CREATE TABLE `dept`
(
    `id`                  bigint(20)   NOT NULL AUTO_INCREMENT COMMENT '数据库主键',
    `code`                varchar(40)  NOT NULL COMMENT '部门唯一业务编码',
    `parent_code`         varchar(40)  NOT NULL DEFAULT '0' COMMENT '父部门业务编码，根部门为0',
    `ancestors`           varchar(500) NOT NULL DEFAULT '0,' COMMENT '祖级物化路径，逗号分隔，如0,或0,dept-root,',
    `name`                varchar(100) NOT NULL COMMENT '部门名称',
    `sort_order`          int(11)      NOT NULL DEFAULT 0 COMMENT '同级排序号，升序排列',
    `leader_account_code` varchar(40)           DEFAULT NULL COMMENT '部门负责人账号编码',
    `phone`               varchar(32)           DEFAULT NULL COMMENT '联系电话',
    `email`               varchar(100)          DEFAULT NULL COMMENT '联系邮箱',
    `status`              tinyint(4)   NOT NULL DEFAULT 1 COMMENT '状态：1-启用，0-停用',
    `create_user`         varchar(40)           DEFAULT NULL COMMENT '创建人业务编码',
    `update_user`         varchar(40)           DEFAULT NULL COMMENT '更新人业务编码',
    `create_time`         datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`         datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted`             tinyint(1)   NOT NULL DEFAULT 0 COMMENT '是否删除：0-否，1-是',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_dept_code` (`code`) USING BTREE,
    KEY `idx_dept_parent_code` (`parent_code`) USING BTREE,
    KEY `idx_dept_ancestors` (`ancestors`(191)) USING BTREE,
    KEY `idx_dept_deleted_status` (`deleted`, `status`) USING BTREE
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_general_ci COMMENT ='部门信息表';

-- 初始化根部门
INSERT INTO `dept` (`code`, `parent_code`, `ancestors`, `name`, `sort_order`, `leader_account_code`, `status`, `deleted`)
VALUES ('dept-root', '0', '0,', '总部', 0, 'admin', 1, 0);

-- --------------------------------------岗位信息表--------------------------------------
DROP TABLE IF EXISTS `position`;
CREATE TABLE `position`
(
    `id`          bigint(20)   NOT NULL AUTO_INCREMENT COMMENT '数据库主键',
    `code`        varchar(40)  NOT NULL COMMENT '岗位唯一业务编码',
    `post_code`   varchar(64)  NOT NULL COMMENT '岗位标识编码（如DEV、PM）',
    `name`        varchar(100) NOT NULL COMMENT '岗位名称',
    `sort_order`  int(11)      NOT NULL DEFAULT 0 COMMENT '排序号，升序排列',
    `status`      tinyint(4)   NOT NULL DEFAULT 1 COMMENT '状态：1-启用，0-停用',
    `remark`      varchar(500)          DEFAULT NULL COMMENT '岗位备注',
    `create_user` varchar(40)           DEFAULT NULL COMMENT '创建人业务编码',
    `update_user` varchar(40)           DEFAULT NULL COMMENT '更新人业务编码',
    `create_time` datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted`     tinyint(1)   NOT NULL DEFAULT 0 COMMENT '是否删除：0-否，1-是',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_position_code` (`code`) USING BTREE,
    KEY `idx_position_post_code` (`post_code`) USING BTREE,
    KEY `idx_position_deleted_status` (`deleted`, `status`) USING BTREE
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_general_ci COMMENT ='岗位信息表';

-- --------------------------------------账户信息表--------------------------------------
DROP TABLE IF EXISTS `account`;
CREATE TABLE `account`
(
    `id`                bigint(20)   NOT NULL AUTO_INCREMENT COMMENT '数据库主键',
    `code`              varchar(255) NOT NULL COMMENT '账户唯一识别，修改操作时必须带着',
    `login_name`        varchar(255) COMMENT '登录名/用户名',
    `user_name`         varchar(255) COMMENT '用户姓名/真实姓名',
    `password`          varchar(255) COMMENT '密码',
    `disabled`          int(11)      NOT NULL DEFAULT 0 COMMENT '是否禁用：0未禁用 1已禁用',
    `email`             varchar(255) COMMENT '邮箱地址',
    `phone_number`      varchar(255) COMMENT '手机号',
    `type`              varchar(255) COMMENT '账户类型:admin表示系统管理员；normal表示普通账户',
    `primary_dept_code` varchar(40)           DEFAULT NULL COMMENT '主部门业务编码（冗余字段，便于列表展示与数据权限过滤）',
    `super_admin`       tinyint(1)   NOT NULL DEFAULT 0 COMMENT '是否内置超级管理员：0-否，1-是',
    `create_user`       varchar(40)           DEFAULT NULL COMMENT '创建人业务编码',
    `deleted`           tinyint(1)   NOT NULL DEFAULT 0 COMMENT '是否删除：0-否，1-是',
    `create_time`       datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`       datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_code` (`code`) USING BTREE,
    UNIQUE KEY `uk_login_name` (`login_name`) USING BTREE,
    KEY `idx_account_primary_dept` (`primary_dept_code`) USING BTREE,
    KEY `idx_account_deleted` (`deleted`) USING BTREE
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_general_ci COMMENT ='账户信息表';

-- 添加初始管理员账户（admin/123456）
INSERT INTO `account` (`code`, `login_name`, `user_name`, `password`, `disabled`, `email`, `phone_number`, `type`,
                       `primary_dept_code`, `super_admin`, `deleted`)
VALUES ('admin', 'admin', '系统管理员',
        '$2a$10$YyspNwNPaOMpKBfVYQUfyeXw5fagDYpSBdVkUoFdIlJJ2zw.b6K6u', 0, NULL, NULL, 'admin',
        'dept-root', 1, 0);

-- --------------------------------------账号部门关联表--------------------------------------
DROP TABLE IF EXISTS `account_dept_link`;
CREATE TABLE `account_dept_link`
(
    `id`           bigint(20)  NOT NULL AUTO_INCREMENT COMMENT '数据库主键',
    `code`         varchar(40) NOT NULL COMMENT '关联记录唯一编码',
    `account_code` varchar(40) NOT NULL COMMENT '账号业务编码',
    `dept_code`    varchar(40) NOT NULL COMMENT '部门业务编码',
    `primary_flag` tinyint(1)  NOT NULL DEFAULT 1 COMMENT '是否主部门：1-是，0-否',
    `leader_flag`  tinyint(1)  NOT NULL DEFAULT 0 COMMENT '是否部门负责人：1-是，0-否',
    `create_time`  datetime    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`  datetime    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted`      tinyint(1)  NOT NULL DEFAULT 0 COMMENT '是否删除：0-否，1-是',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_account_dept_link_code` (`code`) USING BTREE,
    UNIQUE KEY `uk_account_dept_link_pair` (`account_code`, `dept_code`) USING BTREE,
    KEY `idx_account_dept_link_dept` (`dept_code`) USING BTREE
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_general_ci COMMENT ='账号部门关联表';

-- 将初始管理员关联至根部门
INSERT INTO `account_dept_link` (`code`, `account_code`, `dept_code`, `primary_flag`, `leader_flag`, `deleted`)
VALUES ('adl-admin-root', 'admin', 'dept-root', 1, 1, 0);

-- --------------------------------------账号岗位关联表--------------------------------------
DROP TABLE IF EXISTS `account_position_link`;
CREATE TABLE `account_position_link`
(
    `id`            bigint(20)  NOT NULL AUTO_INCREMENT COMMENT '数据库主键',
    `code`          varchar(40) NOT NULL COMMENT '关联记录唯一编码',
    `account_code`  varchar(40) NOT NULL COMMENT '账号业务编码',
    `position_code` varchar(40) NOT NULL COMMENT '岗位业务编码',
    `create_time`   datetime    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`   datetime    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted`       tinyint(1)  NOT NULL DEFAULT 0 COMMENT '是否删除：0-否，1-是',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_account_position_link_code` (`code`) USING BTREE,
    UNIQUE KEY `uk_account_position_link_pair` (`account_code`, `position_code`) USING BTREE,
    KEY `idx_account_position_link_pos` (`position_code`) USING BTREE
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_general_ci COMMENT ='账号岗位关联表';

-- --------------------------------------账户session表--------------------------------------
DROP TABLE IF EXISTS `account_session`;
CREATE TABLE `account_session`
(
    `id`           bigint(20) NOT NULL AUTO_INCREMENT,
    `code`         varchar(40)  DEFAULT NULL COMMENT '会话业务唯一标识',
    `account_code` varchar(255) COMMENT '账户唯一识别',
    `login_name`   varchar(100) DEFAULT NULL COMMENT '登录账号名',
    `user_name`    varchar(100) DEFAULT NULL COMMENT '用户姓名',
    `token`        varchar(255) COMMENT 'token uuid',
    `login_ip`     varchar(64)  DEFAULT NULL COMMENT '登录客户端IP',
    `browser`      varchar(100) DEFAULT NULL COMMENT '浏览器标识',
    `os`           varchar(100) DEFAULT NULL COMMENT '操作系统标识',
    `login_time`   datetime     DEFAULT NULL COMMENT '登录时间',
    `expire_time`  datetime     DEFAULT NULL COMMENT '会话过期时间',
    `create_time`  datetime   NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`  datetime   NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_account_session_code` (`code`) USING BTREE,
    KEY `idx_account_session_account_code` (`account_code`) USING BTREE,
    KEY `idx_account_session_token` (`token`(64)) USING BTREE
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_general_ci COMMENT ='账户session表';

-- --------------------------------------角色信息表--------------------------------------
DROP TABLE IF EXISTS `role`;
CREATE TABLE `role`
(
    `id`          bigint(20) NOT NULL AUTO_INCREMENT COMMENT '数据库主键',
    `code`        varchar(255) COMMENT '角色唯一识别',
    `name`        varchar(255) COMMENT '角色名称',
    `data_scope`  tinyint(4) NOT NULL DEFAULT 5 COMMENT '数据权限范围：1-全部，2-自定义部门，3-本部门，4-本部门及以下，5-仅本人',
    `deleted`     int(11)    NOT NULL DEFAULT 0 COMMENT '是否删除 1已删除，0未删除',
    `create_time` datetime   NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` datetime   NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_code` (`code`) USING BTREE
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_general_ci COMMENT ='角色信息表';

-- --------------------------------------角色自定义数据权限部门关联表--------------------------------------
DROP TABLE IF EXISTS `role_dept_link`;
CREATE TABLE `role_dept_link`
(
    `id`          bigint(20)  NOT NULL AUTO_INCREMENT COMMENT '数据库主键',
    `code`        varchar(40) NOT NULL COMMENT '关联记录唯一编码',
    `role_code`   varchar(40) NOT NULL COMMENT '角色业务编码',
    `dept_code`   varchar(40) NOT NULL COMMENT '部门业务编码',
    `create_time` datetime    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` datetime    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted`     tinyint(1)  NOT NULL DEFAULT 0 COMMENT '是否删除：0-否，1-是',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_role_dept_link_code` (`code`) USING BTREE,
    UNIQUE KEY `uk_role_dept_link_pair` (`role_code`, `dept_code`) USING BTREE,
    KEY `idx_role_dept_link_dept` (`dept_code`) USING BTREE
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_general_ci COMMENT ='角色自定义数据权限部门关联表';

-- --------------------------------------账户角色关联表--------------------------------------
DROP TABLE IF EXISTS `account_role_link`;
CREATE TABLE `account_role_link`
(
    `id`           bigint(20) NOT NULL AUTO_INCREMENT,
    `account_code` varchar(255) COMMENT '账户code',
    `role_code`    varchar(255) COMMENT '角色code',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_account_role` (`account_code`, `role_code`) USING BTREE
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_general_ci COMMENT ='账户角色关联表';

-- --------------------------------------角色权限关联表--------------------------------------
DROP TABLE IF EXISTS `role_permission_link`;
CREATE TABLE `role_permission_link`
(
    `id`              bigint(20) NOT NULL AUTO_INCREMENT,
    `role_code`       varchar(255) COMMENT '角色code',
    `permission_code` varchar(255) COMMENT '权限码',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_role_permission` (`role_code`, `permission_code`) USING BTREE
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_general_ci COMMENT ='角色权限关联表';

-- --------------------------------------登录审计日志记录--------------------------------------
DROP TABLE IF EXISTS `login_audit_log`;
CREATE TABLE `login_audit_log`
(
    `id`                  bigint(20) NOT NULL AUTO_INCREMENT,
    `code`                varchar(255) COMMENT '登录日志唯一编码',
    `account_code`        varchar(255) COMMENT '登录账号的code',
    `account_login_name`  varchar(255) COMMENT '登录账号登录名',
    `account_name`        varchar(255) COMMENT '登录账号用户名',
    `dept_code`           varchar(40) DEFAULT NULL COMMENT '登录账号所属主部门编码',
    `operation_time`      datetime COMMENT '登录/登出时间',
    `result`              varchar(255) COMMENT '操作结果',
    `description`         varchar(255) COMMENT '操作描述',
    `operation_data`      varchar(255) COMMENT '操作数据',
    `client_ip`           varchar(255) COMMENT '客户端ip',
    `last_operation_time` datetime COMMENT '最后一次操作时间',
    `logout_time`         datetime COMMENT '主动退出登陆时间',
    `user_agent`          varchar(2048) COMMENT 'User-Agent信息',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_code` (`code`) USING BTREE,
    KEY `idx_login_audit_log_dept` (`dept_code`) USING BTREE
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_general_ci COMMENT ='登录审计日志记录';

-- --------------------------------------操作审计日志记录--------------------------------------
DROP TABLE IF EXISTS `operation_audit_log`;
CREATE TABLE `operation_audit_log`
(
    `id`                 bigint(20) NOT NULL AUTO_INCREMENT,
    `code`               varchar(255) COMMENT '操作日志唯一编码',
    `model_code`         varchar(255) COMMENT '模块编码',
    `model_name`         varchar(255) COMMENT '所属模块',
    `path`               varchar(255) COMMENT '请求路径',
    `http_method`        varchar(255) COMMENT 'HTTP方法',
    `query_string`       varchar(2048) COMMENT 'Query字符串',
    `user_agent`         varchar(2048) COMMENT 'User-Agent',
    `referer`            varchar(1024) COMMENT 'Referer',
    `request_id`         varchar(255) COMMENT '请求ID',
    `account_code`       varchar(255) COMMENT '登录账号的code',
    `account_login_name` varchar(255) COMMENT '登录账号登录名',
    `account_name`       varchar(255) COMMENT '登录账号用户名',
    `dept_code`          varchar(40) DEFAULT NULL COMMENT '操作人所属主部门编码',
    `client_ip`          varchar(255) COMMENT '客户端ip',
    `operation_time`     datetime COMMENT '操作时间',
    `operation_type`     varchar(255) COMMENT '操作类型',
    `result`             varchar(255) COMMENT '操作结果',
    `description`        longtext COMMENT '操作描述',
    `duration_ms`        bigint(20) COMMENT '处理耗时(ms)',
    `login_log_code`     varchar(40) COMMENT '关联的登录日志编码',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_code` (`code`) USING BTREE,
    KEY `idx_operation_audit_log_dept` (`dept_code`) USING BTREE
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_general_ci COMMENT ='操作审计日志记录';

-- --------------------------------------文件资源表--------------------------------------
DROP TABLE IF EXISTS `general_resource`;
CREATE TABLE `general_resource`
(
    `id`            bigint(20)  NOT NULL AUTO_INCREMENT COMMENT '数据主键',
    `code`          varchar(40) NOT NULL COMMENT '资源code',
    `name`          varchar(255) COMMENT '资源名称(eg:background.png)',
    `original`      varchar(255) COMMENT '资源原始文件名称(eg:background.png)',
    `uri`           varchar(1000) COMMENT '资源访问路径，在前面加上域名就能直接访问的，以/开头',
    `path`          varchar(1000) COMMENT '资源路径，该路径是相对于应用根目录的路径',
    `absolute_path` varchar(1000) COMMENT '绝对路径，该路径是文件相对于服务器的绝对路径',
    `owner_code`    varchar(40) COMMENT '资源拥有者编号，不同的业务自己设置和查询，一个业务记录对应多个资源时借助该编号',
    `storage_type`  varchar(20) NOT NULL DEFAULT 'LOCAL' COMMENT '存储类型：LOCAL/S3',
    `bucket_name`   varchar(100)         DEFAULT NULL COMMENT '对象存储桶名称',
    `object_key`    varchar(500)         DEFAULT NULL COMMENT '对象存储Key或相对路径',
    `file_size`     bigint(20)  NOT NULL DEFAULT 0 COMMENT '文件大小（字节）',
    `content_type`  varchar(120)         DEFAULT NULL COMMENT '文件Content-Type',
    `extension`     varchar(32)          DEFAULT NULL COMMENT '文件扩展名',
    `create_user`   varchar(40)          DEFAULT NULL COMMENT '上传人业务编码',
    `create_time`   datetime    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`   datetime    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
    `deleted`       tinyint(1)  NOT NULL DEFAULT 0 COMMENT '是否删除：0-否，1-是',
    PRIMARY KEY (`id`) USING BTREE,
    UNIQUE KEY `uk_code` (`code`) USING BTREE,
    KEY `idx_general_resource_deleted_time` (`deleted`, `create_time`) USING BTREE
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_general_ci COMMENT ='文件资源表，用于统一记录系统中的资源，例如上传的图片';

-- --------------------------------------数据字典类型表--------------------------------------
DROP TABLE IF EXISTS `sys_dict_type`;
CREATE TABLE `sys_dict_type`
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

INSERT INTO `sys_dict_type` (`code`, `dict_type`, `dict_name`, `status`, `remark`, `deleted`)
VALUES ('dt-sys-common-status', 'sys_common_status', '通用状态', 1, '通用启用/停用状态', 0),
       ('dt-sys-account-disabled', 'sys_account_disabled', '账号状态', 1, '账号正常/禁用状态', 0),
       ('dt-sys-data-scope', 'sys_data_scope', '数据权限范围', 1, '角色数据权限范围枚举', 0);

-- --------------------------------------数据字典项表--------------------------------------
DROP TABLE IF EXISTS `sys_dict_item`;
CREATE TABLE `sys_dict_item`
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

INSERT INTO `sys_dict_item` (`code`, `dict_type`, `item_label`, `item_value`, `sort_order`, `status`, `tag_type`, `remark`, `deleted`)
VALUES ('di-common-status-1', 'sys_common_status', '启用', '1', 1, 1, 'success', '启用状态', 0),
       ('di-common-status-0', 'sys_common_status', '停用', '0', 2, 1, 'error', '停用状态', 0),
       ('di-account-disabled-0', 'sys_account_disabled', '正常', '0', 1, 1, 'success', '账号正常', 0),
       ('di-account-disabled-1', 'sys_account_disabled', '禁用', '1', 2, 1, 'error', '账号已禁用', 0),
       ('di-data-scope-1', 'sys_data_scope', '全部数据权限', '1', 1, 1, 'info', '可查看全部数据', 0),
       ('di-data-scope-2', 'sys_data_scope', '自定义部门数据权限', '2', 2, 1, 'info', '按自定义部门范围查看数据', 0),
       ('di-data-scope-3', 'sys_data_scope', '本部门数据权限', '3', 3, 1, 'default', '仅查看本部门数据', 0),
       ('di-data-scope-4', 'sys_data_scope', '本部门及以下数据权限', '4', 4, 1, 'default', '查看本部门及子部门数据', 0),
       ('di-data-scope-5', 'sys_data_scope', '仅本人数据权限', '5', 5, 1, 'warning', '仅查看本人创建或归属数据', 0);

-- --------------------------------------系统参数配置表--------------------------------------
DROP TABLE IF EXISTS `sys_config`;
CREATE TABLE `sys_config`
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

INSERT INTO `sys_config` (`code`, `config_key`, `config_name`, `config_value`, `config_type`, `built_in`, `remark`, `deleted`)
VALUES ('cfg-sys-site-name', 'sys.site.name', '系统名称', 'Wety Admin', 'STRING', 1, '系统展示名称', 0),
       ('cfg-sys-login-captcha', 'sys.login.captcha.enabled', '登录验证码开关', 'true', 'BOOLEAN', 1, '是否开启登录图形验证码校验', 0),
       ('cfg-sys-pwd-min-len', 'sys.password.minLength', '密码最小长度', '6', 'NUMBER', 1, '用户密码最小长度限制', 0);

-- --------------------------------------站内通知与平台公告表--------------------------------------
DROP TABLE IF EXISTS `sys_notice`;
CREATE TABLE `sys_notice`
(
    `id`           bigint(20)   NOT NULL AUTO_INCREMENT COMMENT '数据库主键',
    `code`         varchar(40)  NOT NULL COMMENT '通知唯一业务编码',
    `title`        varchar(200) NOT NULL COMMENT '通知标题',
    `notice_type`  tinyint(4)   NOT NULL DEFAULT 1 COMMENT '类型：1-系统通知，2-平台公告',
    `content`      text         NOT NULL COMMENT '通知正文',
    `status`       tinyint(4)   NOT NULL DEFAULT 0 COMMENT '状态：0-草稿，1-已发布，2-已撤回',
    `publish_time` datetime              DEFAULT NULL COMMENT '发布时间',
    `create_user`  varchar(40)           DEFAULT NULL COMMENT '创建人业务编码',
    `update_user`  varchar(40)           DEFAULT NULL COMMENT '更新人业务编码',
    `create_time`  datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`  datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted`      tinyint(1)   NOT NULL DEFAULT 0 COMMENT '是否删除：0-否，1-是',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_sys_notice_code` (`code`) USING BTREE,
    KEY `idx_sys_notice_status_time` (`deleted`, `status`, `publish_time`) USING BTREE
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_general_ci COMMENT ='站内通知与平台公告表';

DROP TABLE IF EXISTS `sys_notice_read`;
CREATE TABLE `sys_notice_read`
(
    `id`           bigint(20)  NOT NULL AUTO_INCREMENT COMMENT '数据库主键',
    `notice_code`  varchar(40) NOT NULL COMMENT '通知业务编码',
    `account_code` varchar(40) NOT NULL COMMENT '阅读人账号业务编码',
    `read_time`    datetime    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '阅读时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_sys_notice_read_pair` (`notice_code`, `account_code`) USING BTREE,
    KEY `idx_sys_notice_read_account` (`account_code`) USING BTREE
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_general_ci COMMENT ='站内通知已读状态表';

-- --------------------------------------定时任务调度与日志表--------------------------------------
DROP TABLE IF EXISTS `sys_job`;
CREATE TABLE `sys_job`
(
    `id`              bigint(20)   NOT NULL AUTO_INCREMENT COMMENT '数据库主键',
    `code`            varchar(40)  NOT NULL COMMENT '任务唯一业务编码',
    `job_name`        varchar(100) NOT NULL COMMENT '任务名称',
    `job_group`       varchar(64)  NOT NULL DEFAULT 'DEFAULT' COMMENT '任务分组',
    `bean_name`       varchar(100) NOT NULL COMMENT 'Spring Bean 名称（白名单调度器校验）',
    `method_name`     varchar(100) NOT NULL COMMENT '目标方法名',
    `method_params`   varchar(500)          DEFAULT NULL COMMENT '方法参数（单字符串/JSON参数）',
    `cron_expression` varchar(64)  NOT NULL COMMENT 'Spring Cron 表达式',
    `status`          tinyint(4)   NOT NULL DEFAULT 0 COMMENT '状态：1-运行中，0-已暂停',
    `concurrent`      tinyint(1)   NOT NULL DEFAULT 0 COMMENT '是否允许并发执行：1-允许，0-禁止',
    `remark`          varchar(500)          DEFAULT NULL COMMENT '备注说明',
    `create_user`     varchar(40)           DEFAULT NULL COMMENT '创建人业务编码',
    `update_user`     varchar(40)           DEFAULT NULL COMMENT '更新人业务编码',
    `create_time`     datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`     datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted`         tinyint(1)   NOT NULL DEFAULT 0 COMMENT '是否删除：0-否，1-是',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_sys_job_code` (`code`) USING BTREE,
    KEY `idx_sys_job_deleted_status` (`deleted`, `status`) USING BTREE
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_general_ci COMMENT ='定时任务配置表';

INSERT INTO `sys_job` (`code`, `job_name`, `job_group`, `bean_name`, `method_name`, `method_params`, `cron_expression`, `status`, `concurrent`, `remark`, `deleted`)
VALUES ('job-clean-expired-session', '清理过期会话', 'SYSTEM', 'sessionCleanupJobTask', 'cleanExpiredSessions', NULL, '0 0 3 * * ?', 1, 0, '每日凌晨3点自动清理数据库中已过期的在线会话记录', 0),
       ('job-clean-orphan-files', '清理孤儿临时文件', 'SYSTEM', 'orphanFileCleanupJobTask', 'cleanOrphanFiles', '24', '0 30 3 * * ?', 0, 0, '清理超过指定小时数（默认24小时）未绑定业务归属的临时上传文件', 0);

DROP TABLE IF EXISTS `sys_job_log`;
CREATE TABLE `sys_job_log`
(
    `id`            bigint(20)   NOT NULL AUTO_INCREMENT COMMENT '数据库主键',
    `code`          varchar(40)  NOT NULL COMMENT '日志唯一业务编码',
    `job_code`      varchar(40)  NOT NULL COMMENT '关联任务业务编码',
    `job_name`      varchar(100) NOT NULL COMMENT '任务名称快照',
    `bean_name`     varchar(100) NOT NULL COMMENT 'Bean名称快照',
    `method_name`   varchar(100) NOT NULL COMMENT '方法名快照',
    `method_params` varchar(500)          DEFAULT NULL COMMENT '执行参数快照',
    `status`        tinyint(4)   NOT NULL DEFAULT 1 COMMENT '执行状态：1-成功，0-失败',
    `duration_ms`   bigint(20)   NOT NULL DEFAULT 0 COMMENT '执行耗时（毫秒）',
    `error_message` text                  DEFAULT NULL COMMENT '失败异常摘要',
    `start_time`    datetime     NOT NULL COMMENT '开始时间',
    `end_time`      datetime     NOT NULL COMMENT '结束时间',
    `create_time`   datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_sys_job_log_code` (`code`) USING BTREE,
    KEY `idx_sys_job_log_job_time` (`job_code`, `start_time`) USING BTREE
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_general_ci COMMENT ='定时任务执行日志表';

-- 补充通知与定时任务字典种子
INSERT INTO `sys_dict_type` (`code`, `dict_type`, `dict_name`, `status`, `remark`, `deleted`)
VALUES ('dt-sys-notice-type', 'sys_notice_type', '通知类型', 1, '站内通知与公告类型', 0),
       ('dt-sys-notice-status', 'sys_notice_status', '通知状态', 1, '站内通知草稿/发布/撤回状态', 0),
       ('dt-sys-job-status', 'sys_job_status', '定时任务状态', 1, '定时任务运行/暂停状态', 0);

INSERT INTO `sys_dict_item` (`code`, `dict_type`, `item_label`, `item_value`, `sort_order`, `status`, `tag_type`, `remark`, `deleted`)
VALUES ('di-notice-type-1', 'sys_notice_type', '系统通知', '1', 1, 1, 'info', '定向或系统级通知', 0),
       ('di-notice-type-2', 'sys_notice_type', '平台公告', '2', 2, 1, 'warning', '全员可见公告', 0),
       ('di-notice-status-0', 'sys_notice_status', '草稿', '0', 1, 1, 'default', '未发布草稿', 0),
       ('di-notice-status-1', 'sys_notice_status', '已发布', '1', 2, 1, 'success', '已发布生效', 0),
       ('di-notice-status-2', 'sys_notice_status', '已撤回', '2', 3, 1, 'error', '已撤回下线', 0),
       ('di-job-status-1', 'sys_job_status', '运行中', '1', 1, 1, 'success', '正常调度中', 0),
       ('di-job-status-0', 'sys_job_status', '已暂停', '0', 2, 1, 'default', '已暂停调度', 0);
