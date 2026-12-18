# 任务计划：修复用户删除后登录名无法复用

## 目标

1. 修复软删除用户后原 `login_name` 无法在新增用户、Excel 批量导入用户中复用的缺陷。
2. 保留未删除账号（`deleted = 0`）在数据库层面的物理唯一约束，防止并发创建同名账号。
3. 排查其余业务模块及数据库表是否存在同类软删除后唯一键无法复用的问题。

## 阶段拆解

- [x] **阶段 1：问题排查与全库审计**
  - 定位 `account.uk_login_name` 与 `OrgUserService.existsByLoginName()` 根因。
  - 全库检索所有表 `UNIQUE KEY`、实体 `@SQLRestriction` 与 Service `existsBy*` 查重逻辑，确认其余模块是否受影响。
- [x] **阶段 2：工作区记录与数据库迁移脚本**
  - 新增 Flyway `V5__allow_reusing_deleted_login_name.sql`。
  - 新增 `backend/deploy/sql/upgrade-v5-allow-reusing-deleted-login-name.sql` 与 `rollback-v5-allow-reusing-deleted-login-name.sql`。
  - 同步更新 `backend/deploy/sql/init-db.sql` 与 `docs/00-公共资料/数据库迁移与Flyway使用指南.md`。
- [x] **阶段 3：后端逻辑与单元测试修复**
  - 更新 `OrgUserService.add()` 与 `importUsers()` 查重方法为 `existsByLoginNameAndDeleted(loginName, GlobalConst.NOT)`。
  - 更新 `AccountEntity` 与 `AccountEntityRepository` 相关 Javadoc 注释。
  - 更新并补充 `OrgUserServiceTest` 单元测试用例。
- [x] **阶段 4：构建与脚本验证**
  - 运行 `./scripts/check-sql-sync.sh` 校验 SQL 同步一致性。
  - 运行后端 Maven 单元测试与编译打包验证。
