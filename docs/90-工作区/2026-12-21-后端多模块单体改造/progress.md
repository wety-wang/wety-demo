# 改造进度记录（2026-12-21）

## 阶段进展

- **阶段 1（已完成）**：完成后端包耦合审计，制定 5 模块方案（`demo-common`、`demo-framework`、`demo-system`、`demo-biz`、`demo-admin`）并获用户确认。
- **阶段 2（已完成）**：改造 `backend/pom.xml` 为聚合父 POM，创建 5 个子模块 `pom.xml` 与单向依赖配置。
- **阶段 3（已完成）**：迁移 `demo-common` 与 `demo-framework`，解除 `common -> core` 与 `core -> Application / module.*` 反向依赖（下沉 `DataScopeContext`/`DataScopeContextHolder`、`Sensitive*`、`AccountTypeConst`、`OperationType`，新增 `ScanBasePackageResolver`、`AuthenticationTokenResolver`、`OperationLogRecord`/`OperationLogWriter` SPI）。
- **阶段 4（已完成）**：迁移 `demo-system`（`OperationLogService` 实现 `OperationLogWriter`）与 `demo-admin`（启动类与配置文件/Flyway 脚本），并构建 `demo-biz` 业务占位与示例模块（`BizSampleController`/`Service`/`Converter`/DTO/VO + `README.md`）。
- **阶段 5（已完成）**：迁移全部原有单元测试至对应子模块，拆分适配跨层测试并新增 `demo-biz` 单元测试与 MockMvc 测试。
- **阶段 6（已完成）**：同步更新 `backend/Dockerfile`、`scripts/init-scaffold.sh`、`scripts/check-sql-sync.sh`、`.github/workflows/ci.yml`、`AGENTS.md`、`README.md` 与 `docs/00-公共资料/` 文档，完成全量构建、单元测试、JAR 产物校验与脚手架脚本校验。
