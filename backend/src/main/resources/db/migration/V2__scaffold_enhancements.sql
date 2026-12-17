-- ---------------------------------------------------------------------------
-- 脚手架全栈能力增强增量迁移脚本 (V2)
-- 说明：
--   1. account_session 扩展在线会话元信息（code/login_name/user_name/login_ip/browser/os/login_time/expire_time）
--   2. general_resource 扩展存储类型、S3 桶与对象键、文件大小、MIME、扩展名、上传人与逻辑删除字段
--   3. 新增站内通知表 sys_notice 与通知已读表 sys_notice_read
--   4. 新增轻量定时任务表 sys_job 与任务执行日志表 sys_job_log，并写入内置会话清理任务
--   5. 幂等写入通知与定时任务默认数据字典
-- ---------------------------------------------------------------------------

-- 1. 扩展 account_session 在线会话元信息（幂等）
SET @col_cnt = (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'account_session' AND COLUMN_NAME = 'code');
SET @ddl = IF(@col_cnt = 0,
    'ALTER TABLE `account_session` ADD COLUMN `code` varchar(40) DEFAULT NULL COMMENT ''会话业务唯一标识'' AFTER `id`, ADD COLUMN `login_name` varchar(100) DEFAULT NULL COMMENT ''登录账号名'' AFTER `account_code`, ADD COLUMN `user_name` varchar(100) DEFAULT NULL COMMENT ''用户姓名'' AFTER `login_name`, ADD COLUMN `login_ip` varchar(64) DEFAULT NULL COMMENT ''登录客户端IP'' AFTER `token`, ADD COLUMN `browser` varchar(100) DEFAULT NULL COMMENT ''浏览器标识'' AFTER `login_ip`, ADD COLUMN `os` varchar(100) DEFAULT NULL COMMENT ''操作系统标识'' AFTER `browser`, ADD COLUMN `login_time` datetime DEFAULT NULL COMMENT ''登录时间'' AFTER `os`, ADD COLUMN `expire_time` datetime DEFAULT NULL COMMENT ''会话过期时间'' AFTER `login_time`',
    'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

UPDATE `account_session` SET `code` = REPLACE(UUID(), '-', '') WHERE `code` IS NULL OR `code` = '';

SET @idx_cnt = (SELECT COUNT(*) FROM information_schema.STATISTICS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'account_session' AND INDEX_NAME = 'uk_account_session_code');
SET @ddl = IF(@idx_cnt = 0,
    'ALTER TABLE `account_session` ADD UNIQUE INDEX `uk_account_session_code` (`code`) USING BTREE',
    'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 2. 扩展 general_resource 文件管理与对象存储字段（幂等）
SET @col_cnt = (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'general_resource' AND COLUMN_NAME = 'storage_type');
SET @ddl = IF(@col_cnt = 0,
    'ALTER TABLE `general_resource` ADD COLUMN `storage_type` varchar(20) NOT NULL DEFAULT ''LOCAL'' COMMENT ''存储类型：LOCAL/S3'' AFTER `owner_code`, ADD COLUMN `bucket_name` varchar(100) DEFAULT NULL COMMENT ''对象存储桶名称'' AFTER `storage_type`, ADD COLUMN `object_key` varchar(500) DEFAULT NULL COMMENT ''对象存储Key或相对路径'' AFTER `bucket_name`, ADD COLUMN `file_size` bigint(20) NOT NULL DEFAULT 0 COMMENT ''文件大小（字节）'' AFTER `object_key`, ADD COLUMN `content_type` varchar(120) DEFAULT NULL COMMENT ''文件Content-Type'' AFTER `file_size`, ADD COLUMN `extension` varchar(32) DEFAULT NULL COMMENT ''文件扩展名'' AFTER `content_type`, ADD COLUMN `create_user` varchar(40) DEFAULT NULL COMMENT ''上传人业务编码'' AFTER `extension`, ADD COLUMN `deleted` tinyint(1) NOT NULL DEFAULT 0 COMMENT ''是否删除：0-否，1-是'' AFTER `update_time`',
    'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @idx_cnt = (SELECT COUNT(*) FROM information_schema.STATISTICS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'general_resource' AND INDEX_NAME = 'idx_general_resource_deleted_time');
SET @ddl = IF(@idx_cnt = 0,
    'ALTER TABLE `general_resource` ADD INDEX `idx_general_resource_deleted_time` (`deleted`, `create_time`) USING BTREE',
    'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 3. 站内通知/公告表
CREATE TABLE IF NOT EXISTS `sys_notice`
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

-- 4. 站内通知已读记录表
CREATE TABLE IF NOT EXISTS `sys_notice_read`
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

-- 5. 定时任务调度表
CREATE TABLE IF NOT EXISTS `sys_job`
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

-- 6. 定时任务执行日志表
CREATE TABLE IF NOT EXISTS `sys_job_log`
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

-- 7. 内置示例定时任务：每日凌晨 3 点清理过期在线会话
INSERT INTO `sys_job` (`code`, `job_name`, `job_group`, `bean_name`, `method_name`, `method_params`, `cron_expression`, `status`, `concurrent`, `remark`, `deleted`)
SELECT 'job-clean-expired-session', '清理过期会话', 'SYSTEM', 'sessionCleanupJobTask', 'cleanExpiredSessions', NULL, '0 0 3 * * ?', 1, 0, '每日凌晨3点自动清理数据库中已过期的在线会话记录', 0
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `sys_job` WHERE `code` = 'job-clean-expired-session');

-- 8. 补充数据字典种子（幂等）
INSERT INTO `sys_dict_type` (`code`, `dict_type`, `dict_name`, `status`, `remark`, `deleted`)
SELECT 'dt-sys-notice-type', 'sys_notice_type', '通知类型', 1, '站内通知与公告类型', 0
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `sys_dict_type` WHERE `code` = 'dt-sys-notice-type');

INSERT INTO `sys_dict_type` (`code`, `dict_type`, `dict_name`, `status`, `remark`, `deleted`)
SELECT 'dt-sys-notice-status', 'sys_notice_status', '通知状态', 1, '站内通知草稿/发布/撤回状态', 0
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `sys_dict_type` WHERE `code` = 'dt-sys-notice-status');

INSERT INTO `sys_dict_type` (`code`, `dict_type`, `dict_name`, `status`, `remark`, `deleted`)
SELECT 'dt-sys-job-status', 'sys_job_status', '定时任务状态', 1, '定时任务运行/暂停状态', 0
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `sys_dict_type` WHERE `code` = 'dt-sys-job-status');

INSERT INTO `sys_dict_item` (`code`, `dict_type`, `item_label`, `item_value`, `sort_order`, `status`, `tag_type`, `remark`, `deleted`)
SELECT 'di-notice-type-1', 'sys_notice_type', '系统通知', '1', 1, 1, 'info', '定向或系统级通知', 0
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `sys_dict_item` WHERE `code` = 'di-notice-type-1');

INSERT INTO `sys_dict_item` (`code`, `dict_type`, `item_label`, `item_value`, `sort_order`, `status`, `tag_type`, `remark`, `deleted`)
SELECT 'di-notice-type-2', 'sys_notice_type', '平台公告', '2', 2, 1, 'warning', '全员可见公告', 0
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `sys_dict_item` WHERE `code` = 'di-notice-type-2');

INSERT INTO `sys_dict_item` (`code`, `dict_type`, `item_label`, `item_value`, `sort_order`, `status`, `tag_type`, `remark`, `deleted`)
SELECT 'di-notice-status-0', 'sys_notice_status', '草稿', '0', 1, 1, 'default', '未发布草稿', 0
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `sys_dict_item` WHERE `code` = 'di-notice-status-0');

INSERT INTO `sys_dict_item` (`code`, `dict_type`, `item_label`, `item_value`, `sort_order`, `status`, `tag_type`, `remark`, `deleted`)
SELECT 'di-notice-status-1', 'sys_notice_status', '已发布', '1', 2, 1, 'success', '已发布生效', 0
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `sys_dict_item` WHERE `code` = 'di-notice-status-1');

INSERT INTO `sys_dict_item` (`code`, `dict_type`, `item_label`, `item_value`, `sort_order`, `status`, `tag_type`, `remark`, `deleted`)
SELECT 'di-notice-status-2', 'sys_notice_status', '已撤回', '2', 3, 1, 'error', '已撤回下线', 0
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `sys_dict_item` WHERE `code` = 'di-notice-status-2');

INSERT INTO `sys_dict_item` (`code`, `dict_type`, `item_label`, `item_value`, `sort_order`, `status`, `tag_type`, `remark`, `deleted`)
SELECT 'di-job-status-1', 'sys_job_status', '运行中', '1', 1, 1, 'success', '正常调度中', 0
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `sys_dict_item` WHERE `code` = 'di-job-status-1');

INSERT INTO `sys_dict_item` (`code`, `dict_type`, `item_label`, `item_value`, `sort_order`, `status`, `tag_type`, `remark`, `deleted`)
SELECT 'di-job-status-0', 'sys_job_status', '已暂停', '0', 2, 1, 'default', '已暂停调度', 0
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `sys_dict_item` WHERE `code` = 'di-job-status-0');
