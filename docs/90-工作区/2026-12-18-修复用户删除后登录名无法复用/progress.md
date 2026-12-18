# 执行进度：修复用户删除后登录名无法复用

- 2026-12-18：完成根因定位与全库其余模块排查，确认仅 `account` 表与 `OrgUserService` 存在软删除后唯一键/查重无法复用问题；确定采用 MySQL 8.0 虚拟生成列 `active_login_name` 唯一索引方案并获用户确认。
- 2026-12-18：完成 `V5__allow_reusing_deleted_login_name.sql`、`upgrade-v5-allow-reusing-deleted-login-name.sql`、`rollback-v5-allow-reusing-deleted-login-name.sql`、`init-db.sql` 及 `数据库迁移与Flyway使用指南.md` 同步更新；修改 `OrgUserService`、`AccountEntity`、`AccountEntityRepository` 与 `OrgUserServiceTest`；通过 `./scripts/check-sql-sync.sh` 及 JDK 21 `mvn -f backend/pom.xml test`（159/159 用例通过）。
