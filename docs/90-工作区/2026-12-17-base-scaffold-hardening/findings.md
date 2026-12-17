# 审查发现与关键技术记录

## 代码审查核心发现（18 项）
1. **P0**：`AppThreadLocalCleanFilter` 位于过滤器链末端（order=4）且无 `try/finally`，结合 `AppThreadLocal.putCurrentAccount` 非空跳过赋值，存在跨用户身份串号漏洞。
2. **P0**：文件上传无扩展名/MIME/魔数白名单，`/static/**` 免登录直出存在存储型 XSS；下载接口无归属权与路径穿越校验；`uri` 缺少 `/static` 前缀。
3. **P0**：`OperationLogController.queryModuleTree()` 原地修改 `PermissionCache` 共享节点，一次访问永久销毁全系统叶子权限树。
4. **P0**：`SM2Utils` 硬编码私钥，且 Java 21 依赖 `sm-crypto` + `nashorn-core` 通过 JS 引擎执行 SM2。
5. **P0**：URL Query 签名未保护请求体且无 Nonce；`AuthorizationFilter` 默认关闭且对未标注接口 Fail-Open。
6. **P1**：`OrgUserService.syncRoleLinks` 缺失 `flush()` 易导致唯一键冲突；存在角色分配垂直越权与兼职部门覆盖丢失。
7. **P1**：`GlobalHandlerExceptionResolver` 将原始异常消息直出前端；全库缺失 `spring-boot-starter-validation` 与 `@Valid`。
8. **P1**：`PageableDTO` 无分页上限与排序字段白名单校验。
9. **P1**：前端 401/登出清理不完整、无并发防抖、网络异常无提示且 reject `undefined`；路由守卫 `catch` 分支误判异常类型导致放行受保护页面。
10. **P1**：`DataScope` 仅对 `CriteriaQueryObject` 生效，且存在部门展开 N+1 / 全表扫描、停用部门未过滤、`LIKE` 通配符未转义与父类字段未扫描。
11. **P2**：单请求叠加多次同步 DB 读写（`account_session` + `login_audit_log`）；操作日志同步落库且 `user_agent`/`query_string`/`referer` 仅 `varchar(255)` 易截断报错。
12. **P2**：`AppWebMvcConfigurer` 重建裸 `ObjectMapper` 破坏 Spring Boot Jackson 配置。
13. **P2**：验证码依赖单机 `HttpSession`，文件绑定本地磁盘，阻碍集群水平扩展。
14. **P2**：`app.sh` 包名不匹配、`-jar` 参数顺序错误、`tail -f` 阻塞自动化发布。
15. **P2**：下拉接口全表拉取无权限控制、`logout` 为 GET、改密缺事务、`PermissionService`/`DeptService` 边界校验不足。
16. **P3**：`README.md`、`AGENTS.md`、`.env` 与实际代码明显漂移。
17. **P3**：后端存在多处死代码（`BaseDao`、老 `User*DTO`、`AccountInfoVO`、`LogInterceptor`、`FieldModificationCollector`、`TransactionalIgnoreException`）与 `BEWTEEN` 拼写错误。
18. **P3**：前端业务页均未接入权限码控制；`DashboardWorkplace` 标题笔误、`vite.config.ts` 重复配置（注：Demo 示例页面按用户要求全部保留）。

## 环境事实
- JDK 21 路径：`/Library/Java/JavaVirtualMachines/jdk-21.jdk/Contents/Home`（系统默认 PATH 为 JDK 17，执行 Maven 需显式指定 `JAVA_HOME`）。
- Maven 3.9.16，Node v24.14.0，pnpm 9.12.3。
- 用户审批新增依赖：`bcprov-jdk18on`、`spring-boot-starter-validation`、`spring-boot-starter-cache`、`caffeine`、`spring-boot-starter-actuator`；**不引入 Flyway**。
