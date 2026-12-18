# 调研发现（2026-12-18）

## 1. 会话表约束与多端并发登录
- `V0__init_schema.sql` 中 `account_session` 存在 `UNIQUE KEY uk_account_code (account_code)`。
- 实施多端并发登录（方案 A）必须通过 Flyway `V3` 删除 `uk_account_code` 并改为普通索引 `idx_account_code`，同步更新 `backend/deploy/sql/` 下全量/升级/回滚脚本。
- 多端模式下，`LoginService.logout()`、`editPassword()`、`updateProfile()` 不可再按 `findFirstByAccountCodeOrderByIdDesc` 操作单一会话：`logout()` 需按当前请求提取的 Bearer Token 精准删除当前会话；`editPassword()` 需使该账号全部会话失效；`updateProfile()` 需刷新该账号全部在线会话的 `authSession` 缓存。

## 2. 软删除实体与物理唯一索引冲突点
- `AccountEntity` (`uk_login_name`)、`OrgUserService.add()` 使用 `existsByLoginName(loginName)` 检查全局未删与已删账号，防止物理唯一键冲突。因此 `AccountEntity` 等存在全局唯一索引（未带 `deleted` 的 `UNIQUE KEY`）的实体**不可盲目添加 `@SQLRestriction("deleted = 0")`**，否则会破坏新建防冲突校验。

## 3. CORS 与自定义 Servlet Filter 顺序
- 项目未使用 Spring Security FilterChain，而是自定义了 `AuthenticationFilter` (order=1) 和 `AuthorizationFilter` (order=2) 拦截 `/bac/*`。
- 仅配 `WebMvcConfigurer.addCorsMappings` 会在 `AuthenticationFilter` 之后执行，导致浏览器 `OPTIONS` 预检请求因无 Token 直接返回 401。必须在 `FilterConfig` 中以最高优先级（或低于 `AppThreadLocalCleanFilter` 的 `Ordered.HIGHEST_PRECEDENCE + 1`）注册 `CorsFilter`。

## 4. Redis Jackson 类型白名单
- `RedisCacheConfig` 当前使用 `LaissezFaireSubTypeValidator.instance` + `DefaultTyping.NON_FINAL`。需收敛为 `BasicPolymorphicTypeValidator.builder()` 白名单，覆盖 `com.wety.demo.`、`java.util.`、`java.time.`、`java.lang.` 等基础包。

## 5. 环境说明
- 默认 `java` 命令非 JDK 21，需通过 `/usr/libexec/java_home -v 21` 定位 JDK 21 运行 Maven 构建与测试。
