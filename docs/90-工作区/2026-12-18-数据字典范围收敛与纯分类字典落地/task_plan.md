# 任务计划：数据字典范围收敛与纯分类字典落地

## 目标
将强业务逻辑的状态/权限枚举从数据字典移回业务代码常量，仅保留并落实现有纯分类/选项型字典（`sys_notice_type`、`sys_job_group`），打通“字典配置 -> 前端 `DictSelect`/`DictTag` -> 后端校验与展示”全链路。

## 阶段规划
1. **调研与工作区初始化**（已完成）：核查全库 18 张表及前后端字典引用，确认 5 组强业务状态字典（移出）与 2 组纯分类字典（`sys_notice_type` 保留、`sys_job_group` 新增）。
2. **后端与数据库改造**（已完成）：
   - `OrgUserService` 移除 `sys_account_disabled` 字典耦合，导出直接使用状态常量。
   - `SysNoticeAddDTO` / `SysNoticeUpdateDTO` / `SysNoticeService` 放开 `@Max(2)` 硬编码并支持 `sys_notice_type` 字典校验。
   - 新增 `upgrade-v4-trim-builtin-dicts.sql` / `rollback-v4-trim-builtin-dicts.sql` / `V4__trim_builtin_dicts.sql` 并同步 `init-db.sql`。
3. **前端页面改造**（已完成）：
   - 7 个强业务状态页面/组件移出 `useDict` / `DictTag`，改回业务常量与 `<a-tag>`。
   - `notice`（含 `notice-edit-modal`、`notice/index.vue`、`notice-bell`）和 `job`（含 `job-edit-modal`、`job/index.vue`）全面接入 `DictSelect`、`DictTag` 与 `useDict`。
4. **测试与构建验证**（已完成）：执行后端单元测试、SQL 一致性脚本、前端 ESLint、类型检查与生产构建。
