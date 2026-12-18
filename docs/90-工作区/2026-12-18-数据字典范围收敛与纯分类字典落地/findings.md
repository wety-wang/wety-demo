# 调研发现：数据字典使用边界与代码核查

## 1. 强业务逻辑状态/权限枚举（移出数据字典）
- `sys_account_disabled`（用户管理）：`user/index.vue` 行动作写死 `0/1` 切换，`user-edit-modal` 隐藏编辑状态且新增写死 radio，`OrgUserService.normalizeDisabled` 仅允许 `0/1`。
- `sys_common_status`（部门、岗位、字典管理）：控制数据可用性，弹窗均写死 `1/0` radio。
- `sys_data_scope`（角色管理）：后端枚举 `DataScopeEnum` 直接控制 SQL 数据权限过滤分支，前端 `role/index.vue` 已有 `DATA_SCOPE_OPTIONS` / `DATA_SCOPE_MAP`。
- `sys_notice_status`（通知公告）：后端 `STATUS_DRAFT/STATUS_PUBLISHED/STATUS_WITHDRAWN` 控制 `publishTime` 写入与 SSE 推送。
- `sys_job_status`（定时任务）：控制任务调度器 `SysJobScheduler` 启停。

## 2. 纯分类/选项型字典（保留/新增）
- `sys_notice_type`（通知类型）：后端 `SysNoticeService` 无分支逻辑，但 `SysNoticeAddDTO` / `SysNoticeUpdateDTO` 原先存在 `@Max(2)` 硬编码校验，需放宽并与 `sys_notice_type` 字典联动校验；前端 `notice-edit-modal` 原写死 radio 需改为 `DictSelect`，`notice/index.vue` 筛选需改为 `useDict`，`notice-bell` 需使用 `useDict` 动态解析标签与颜色。
- `sys_job_group`（定时任务分组）：`sys_job.job_group` 仅作分组标签，原前后端口径依赖手填输入框（placeholder `SYSTEM / DEFAULT`），改为字典后通过 `DictSelect` 与 `DictTag` 规范化管理。
