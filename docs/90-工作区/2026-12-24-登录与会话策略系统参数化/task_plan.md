# 任务计划：登录会话与失败锁定策略系统参数化

## 目标
将登录会话超时时间（分钟）、是否允许同一账号多端并发登录、连续登录失败最大尝试次数、达到阈值后的锁定时长（分钟）等 4 项认证安全配置迁移至 `sys_config` 系统参数表，并支持在系统管理页面实时配置生效，同时保留 `application.yaml` 配置作为缺失/异常兜底默认值。

## 实施步骤
1. **数据库与迁移脚本**：新增 Flyway `V7` 脚本及 `deploy/sql/` 对应的升级/回滚脚本，同步更新 `init-db.sql`。
2. **缓存与系统参数服务**：调整 `CACHE_LOGIN_FAIL_COUNT` 容器兜底 TTL，并在 `SysConfigService` 中补充 4 个参数键常量、类型格式校验与内置参数取值范围校验。
3. **认证与会话服务改造**：改造 `LoginService`、`AuthenticationCheckerImpl`、`OnlineSessionService`，统一优先读取 `SysConfigService`（保留 `@Value` 兜底），并将登录失败计数改为带时间戳的 `LoginFailRecord` 以支持锁定时长动态调大/调小实时生效。
4. **前端系统参数页面优化**：在 `ConfigEditModal` 与参数列表中针对 `BOOLEAN`、`NUMBER` 类型提供直观控件和校验。
5. **测试与验证**：补充和更新后端单元测试，运行 `check-sql-sync.sh`、Maven 测试以及前端 typecheck / build / lint。
