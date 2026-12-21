# 后端多模块单体改造任务计划（2026-12-21）

## 1. 目标

将 `backend/` 从单模块 Spring Boot 工程重构为 5 个子模块的多模块单体工程（`demo-*` 统一命名）：

- `demo-common`：通用基础设施、常量/异常、响应模型、JPA 查询底座、工具类、Excel 工具、敏感数据脱敏、基础 `common.entity` 实体与 Repository。
- `demo-framework`：Web Filter 链、认证/鉴权扫描器、AOP（操作日志、防重/限流）、DataScope、缓存/Redis 配置、协调存储、全局响应与异常处理、XSS 校验。
- `demo-system`：底座业务模块（`common`、`organization`、`user`、`system`、`auditlog`、`file`、`job`、`notice`）。
- `demo-biz`：二开业务占位与完整使用示例模块（严格遵循 `AGENTS.md` 规范，含 Controller/Service/Converter/DTO/VO 与单测）。
- `demo-admin`：唯一启动装配模块（`Application.java`、`application*.yaml`、`log4j*.xml`、Flyway `db/migration/`），产出单一可执行胖 JAR。

依赖关系严格单向：`demo-admin` -> (`demo-system`, `demo-biz`) -> `demo-framework` -> `demo-common`。

## 2. 执行阶段

- [x] **阶段 1**：现状依赖审计与改造方案确认
- [x] **阶段 2**：搭建聚合父 POM 与 5 个子模块 POM
- [x] **阶段 3**：迁移 `demo-common`、`demo-framework` 并破除全部反向/循环依赖
- [x] **阶段 4**：迁移 `demo-system`、`demo-admin` 与构建 `demo-biz` 业务示例模块
- [x] **阶段 5**：迁移并适配全部 37 个原单元测试及新增 `demo-biz` 测试
- [x] **阶段 6**：更新 `Dockerfile`、`init-scaffold.sh`、`ci.yml`、`AGENTS.md`、`README.md` 并执行全量构建与测试验证
