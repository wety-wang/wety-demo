# 任务计划：角色权限漏洞修复与菜单权限对齐

## 1. 目标与边界
- **目标**：修复角色管理和权限模块实测发现的 4 项问题及全系统菜单与权限显示问题，**不改动任何脚手架演示模块**。
- **范围**：
  1. 角色菜单权限、数据权限及角色用户绑定的越权漏洞修复（前后端闭环）。
  2. 个人中心 `/account/center` 所属角色展示补全。
  3. 角色成员“选择用户”弹窗字段统一、已关联用户过滤及弹窗状态重置。
  4. 业务菜单 `meta.access` 收敛、跨模块 `dependencyCodes` 补充、权限变更后前端菜单路由即时刷新、文件管理上传按钮权限对齐。

## 2. 实施阶段
- **阶段 1**：创建工作区记录并核查现有测试结构。
- **阶段 2**：后端统一权限边界校验抽取与落地（`RolePermissionBoundaryChecker` 或 `RoleService`/`PermissionService` 复用）+ `AccountDetailVO` 角色与数据范围摘要补全 + `RoleUserInfoVO`/筛选完善。
- **阶段 3**：后端跨模块 `dependencyCodes` 补充与 `FileManageController` 上传权限对齐。
- **阶段 4**：前端 `dynamic-routes` 业务路由权限收敛、Store 权限刷新、弹窗边界控制与状态重置、文件管理上传对齐。
- **阶段 5**：补充单元测试，执行后端 `mvn test` 与前端 `pnpm build` / `lint` / `type-check` 验证。
