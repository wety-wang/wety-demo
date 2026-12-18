# 任务计划：单机 SSE 保活、安全与鉴权加固、数据与运维优化

## 目标范围
1. 修复单实例下 SSE 长连接心跳保活与 Nginx 代理缓冲/超时问题（含单实例缓存默认对齐 Caffeine）。
2. 修复第二部分全部 5 项安全与鉴权短板（其中第 4 点多端并发登录采用**方案 A：改索引 + 配置开关**）。
3. 落地第五部分数据层、文件存储、可观测性与优雅停机优化（不擅自新增生产依赖）。
4. 输出优雅停机/重启与新版本发布上线完整 SOP。

## 明确不做（用户指示）
- 不处理第三部分（菜单管理表/动态菜单、代码生成器、OpenAPI 前端类型同步、多租户、工作流/SSO）。
- 不处理第四部分（CI 流水线补全、前端 Vitest/Playwright、前端模板瘦身与伪国际化清理）。

## 实施步骤
1. [x] 现状调研与表结构/软删除约束核查
2. [x] 修复 SSE 心跳保活、优雅停机清理与 `nginx.conf` 代理缓冲配置
3. [x] 修复生产默认弱配置与 Actuator 暴露收敛（`application*.yaml`）
4. [x] 实现可信代理 IP 校验与 `X-Forwarded-For` 防伪造（`HttpServletRequestUtil` + `ClientIpSyncFilter` + 单测）
5. [x] 收紧 Redis Jackson 多态反序列化白名单（`RedisCacheConfig` + 单测）
6. [x] 实现角色/账号权限缓存及联动失效（`CacheConfiguration`、`RedisCacheConfig`、`PermissionService`、`RoleService`、`RoleUserService`、`OrgUserService`）
7. [x] 实现多端并发登录开关与精确会话管理（Flyway `V3` + `deploy/sql` 同步 + `LoginService` + `AuthenticationFilter`）
8. [x] 增加可配置前置 `CorsFilter`（`FilterConfig`）放行跨域与 `OPTIONS` 预检
9. [x] 落地数据层优化（`BaseAuditEntity`、`@SQLRestriction` 安全范围、`scripts/check-sql-sync.sh`）
10. [x] 落地文件存储优化（`OrphanFileCleanupJobTask` + S3 `S3Presigner` 预签名直传/下载接口）
11. [x] 落地优雅停机配置（`server.shutdown: graceful`、线程池优雅等待）与 `log4j-json.xml` 结构化日志支持
12. [x] 补充/更新单元测试并执行全量验证
