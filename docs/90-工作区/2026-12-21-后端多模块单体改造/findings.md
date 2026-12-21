# 架构耦合调研与发现（2026-12-21）

## 1. 现状统计

- 后端原有单模块结构：`backend/pom.xml`（Spring Boot 3.5.16、Java 21、MapStruct 1.6.3、Flyway）。
- 源码规模：主源码 261 个 `.java` 文件，测试源码 37 个 `.java` 文件。

## 2. 拆分为多模块前必须解除的反向依赖

1. **`common` -> `core` 反向依赖**
   - `BaseRepositoryImpl` 引用 `core.datascope.DataScopeContext` 与 `core.misc.AppThreadLocal`。
   - `ExcelUtils` 引用 `core.sensitive.Sensitive` 与 `core.sensitive.SensitiveDataMasker`。
   - **解法**：将 `Sensitive*`（`Sensitive`、`SensitiveType`、`SensitiveDataMasker`、`SensitiveContext`、`SensitiveJsonSerializer`）与 `DataScopeContext`、`DataScopeContextHolder`（供 `AppThreadLocal` 委托）下沉至 `demo-common`。

2. **`core` -> `Application` 与 `module.*` 反向依赖**
   - `PermissionScanListener`、`LoginOnlyScanListener`、`NoLoginScanListener` 直接引用 `com.wety.demo.Application`。
     - **解法**：从 `ContextRefreshedEvent.getApplicationContext()` 动态获取标注 `@SpringBootApplication` 的主类包名（兜底 `com.wety.demo`）。
   - `AuthenticationFilter` 直接调用 `module.user.support.AuthenticationCheckerImpl.resolveToken(request)`。
     - **解法**：将纯请求 Token 提取逻辑抽离到 `core.authentication.AuthenticationTokenResolver`（`demo-framework`），`AuthenticationCheckerImpl` 与 `LoginService` 复用该工具类。
   - `DataScopeResolver` 引用 `module.user.constant.AccountTypeConst.ADMIN`。
     - **解法**：将 `AccountTypeConst` 下沉至 `demo-common`（`com.wety.demo.common.constant.AccountTypeConst`）。
   - `OperationLog` 注解与 `UserOperationLogAop` 直接依赖 `module.auditlog.constant.OperationType`、`OperationLogAddDTO`、`OperationLogService`。
     - **解法**：在 `demo-common` 定义 `OperationType`；在 `demo-framework` 定义 `OperationLogRecord` 与 `OperationLogWriter` SPI 接口（`UserOperationLogAop` 仅依赖该接口）；`OperationLogService` 在 `demo-system` 中实现 `OperationLogWriter`。

3. **测试文件跨层耦合**
   - `RequestMappingPermissionScannerTest` 位于 `core.authorization` 但扫描 `com.wety.demo.module` 真实控制器。
     - **解法**：在 `demo-framework` 保留针对测试夹具控制器的扫描测试，在 `demo-system` 保留真实业务控制器的权限映射验证测试。
   - `UserOperationLogAopTest` 同时测 `UserOperationLogAop.sanitizeQueryString` 与 `OperationLogService.addOperationLogAsync`。
     - **解法**：拆分为 `demo-framework` 的 `UserOperationLogAopTest`（脱敏 + AOP SPI 写入测试）与 `demo-system` 的 `OperationLogServiceTest`（入库字段截断测试）。
   - `RedisCacheConfigTest` 直接引用 `DeptTreeVO` 与 `AuthenticationCheckerImpl.CachedAuthSession`。
     - **解法**：`demo-framework` 测试框架自身类型及内置黑名单拦截；`demo-system` 补充 `DeptTreeVO` / `CachedAuthSession` 序列化兼容性测试。

4. **配套脚本与构建链路**
   - `ClassUtil.getAllClassByPackageName` 已使用 `classpath*:<pkg>/**/*.class`，天然兼容多模块目录及 Spring Boot 3 nested JAR。
   - `backend/Dockerfile`、`scripts/init-scaffold.sh`、`.github/workflows/ci.yml` 均假定单 POM，需同步适配聚合工程与 `demo-admin` 产出路径。
