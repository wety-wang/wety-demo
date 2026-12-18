# 调研发现：用户删除后登录名无法复用与全库排查

## 1. 根因分析

1. **数据库层**：`account` 表（`init-db.sql` 与 `V0__init_schema.sql`）定义了 `UNIQUE KEY uk_login_name (login_name)`，未区分 `deleted` 状态，软删除（`deleted = 1`）后记录仍占用唯一索引。
2. **服务层**：`OrgUserService.add()`（第 263 行）与 `OrgUserService.importUsers()`（第 914 行）均调用 `accountEntityRepository.existsByLoginName(loginName)`，未过滤 `deleted = 0`。
3. **删除逻辑**：`OrgUserService.delete()` 仅设置 `deleted = 1` 并清理关联及会话，不释放 `uk_login_name`。
4. **下游影响核查**：`LoginService.login()`、`LoginLogService` 与 `OrgUserService.listPageable()` 均已显式过滤 `deleted = 0`，复用登录名会生成新 `code`，与历史已删除账号隔离。

## 2. 全库其余模块排查结论

全面核查 `backend/deploy/sql/init-db.sql`、`V*.sql` 中全部 `UNIQUE KEY`、实体 `@SQLRestriction("deleted = 0")` 及所有 Repository/Service 的 `existsBy*` / `findBy*` 查重逻辑：

- **部门（`dept` / `DeptService`）**：表仅 `uk_dept_code (code)`；查重使用 `existsByParentCodeAndNameAndDeleted(..., GlobalConst.NOT)`，删除后名称可复用，无问题。
- **岗位（`position` / `PositionService`）**：表仅 `uk_position_code (code)`；查重使用 `existsByPostCodeAndDeleted` 与 `existsByNameAndDeleted`，删除后可复用，无问题。
- **角色（`role` / `RoleService`）**：表仅 `uk_code (code)`；查重使用 `existsByNameAndDeleted`，删除后可复用，无问题。
- **数据字典（`sys_dict_type` / `sys_dict_item` / `SysDictService`）**：表仅 `code` 唯一索引；查重全部带 `deleted = 0`，删除后可复用，无问题。
- **系统参数（`sys_config` / `SysConfigService`）**：表仅 `uk_sys_config_code (code)`；查重使用 `existsByConfigKeyAndDeleted`，删除后可复用，无问题。
- **定时任务 / 通知公告 / 文件资源（`sys_job` / `sys_notice` / `general_resource`）**：仅 `code` 唯一索引，无业务名称/编码全局唯一冲突，无问题。
- **关联表（`account_dept_link`、`account_position_link`、`role_dept_link`、`account_role_link`、`role_permission_link`、`sys_notice_read`）**：清理关联方法（如 `deleteByAccountCode`）均为物理删除（无 `@SQLDelete`），重新绑定不会因软删除占位触发 `uk_*_pair` 冲突。

**结论**：全库仅 `account` 表及 `OrgUserService` 存在“软删除后登录名无法复用”的缺陷。

## 3. 选定方案

采用 **MySQL 8.0 虚拟生成列唯一索引 + 服务层过滤未删除记录**：
- `account` 表移除 `uk_login_name`，新增普通索引 `idx_account_login_name (login_name)`，新增虚拟列 `active_login_name varchar(255) GENERATED ALWAYS AS (IF(deleted = 0, login_name, NULL)) VIRTUAL` 并建 `UNIQUE KEY uk_account_active_login_name (active_login_name)`。
- `OrgUserService.add()` 与 `importUsers()` 改为调用 `existsByLoginNameAndDeleted(loginName, GlobalConst.NOT)`。
