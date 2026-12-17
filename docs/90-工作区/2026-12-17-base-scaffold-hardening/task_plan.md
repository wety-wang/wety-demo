# 通用底座代码审查全量修复与基础设施升级计划

## 任务目标
围绕代码审查发现的 18 项问题（保留前端所有 Demo 示例页面与图表依赖），全量完成安全止血、核心认证与基础设施重构、业务缺陷修复、数据字典与系统参数模块新增、前端权限与状态修复、Docker/CI/初始化脚本补齐以及文档规范对齐。

## 关键架构与契约约定

### 1. 认证与会话契约
- 请求头：`Authorization: Bearer <token>`（后端同时兼容无 `Bearer ` 前缀的原始 Token）；彻底移除 URL Query 的 `ACCOUNTNAME`/`TIMESTAMP`/`SIGN`。
- 登出接口：`POST /bac/common/logout`。
- 无状态验证码：
  - 新增 `GET /bac/common/captcha` 返回 `{ captchaKey, imageBase64 }`；
  - 兼容保留 `GET /bac/common/getVerifyImage`（响应头输出 `X-Captcha-Key`，验证码存入 Cache）；
  - `LoginDTO` 支持 `captchaKey`（可选兼容旧 HttpSession 兜底），校验后立即失效。
- 登录失败锁定：按 `loginName` 在缓存中计数，15 分钟内连续失败 5 次锁定 15 分钟，登录成功清零。
- SM2 公钥下发：新增 `@NoLogin` `GET /bac/common/publicKey` 返回 `{ publicKey }`；后端改用 BouncyCastle 纯 Java 实现（兼容前端 `sm-crypto` 的 `C1C2C3` 密文），密钥由配置/环境变量注入。
- 授权默认开启（`application.authorization.switch=true`）且 Fail-Closed：新增 `@LoginOnly` 注解标注仅需登录的通用接口；其余 `/bac/**` 未标 `@NoLogin`/`@LoginOnly`/`@Permission` 一律拒绝。

### 2. 统一响应、异常、TraceId 与校验
- `AppThreadLocalCleanFilter` 置顶（`Ordered.HIGHEST_PRECEDENCE`），内置 `traceId` 生成/透传至 MDC 与 `X-Request-Id` 响应头，并在 `try/finally` 中清理 `AppThreadLocal` 与 MDC。
- 引入 `spring-boot-starter-validation`，全接口使用 `@Valid`；用 `@RestControllerAdvice` 统一实现 `GlobalResponseBodyAdvice` + `GlobalExceptionHandler`，移除自定义 `HttpMessageConverter` 包装与 `GlobalHandlerExceptionResolver`。
- 分页返回结构保持 `{ content, pageable: { pageSize, pageNumber, offset, totalRow, totalPages, numberOfElements } }` 与前端完全兼容；`ResponseResult` 增加 `traceId`。

### 3. 新增系统管理模块契约（权限体系 `103-00-00`）
- 数据字典：`sys_dict_type`、`sys_dict_item`
  - `/bac/system/dict/type/{listPageable,add,update,delete}` (`103-01-01` ~ `103-01-04`)
  - `/bac/system/dict/item/{listPageable,add,update,delete}` (`103-01-05` ~ `103-01-08`)
  - `/bac/system/dict/item/listByType` (`GET`, `@LoginOnly`, 参数 `dictType`)
- 系统参数：`sys_config`
  - `/bac/system/config/{listPageable,add,update,delete}` (`103-02-01` ~ `103-02-04`)
  - `/bac/system/config/getByKey` (`GET`, `@LoginOnly`, 参数 `configKey`)

### 4. SQL 脚本规范
- 新增 `backend/deploy/sql/upgrade-v1-scaffold-hardening.sql` 与 `backend/deploy/sql/rollback-v1-scaffold-hardening.sql`，同步更新 `backend/deploy/sql/init-db.sql`。
- 关闭 `ddl-auto: update`（改为 `none`）。

## 执行阶段
- [x] Phase 1：环境确认与工作区规划建档
- [x] Phase 2：后端核心底座重构（依赖/配置/过滤器/SM2/认证授权/缓存/响应/异常/校验/分页）
- [x] Phase 3A：后端业务缺陷修复（权限树缓存、OrgUserService、DataScope、审计日志异步化、文件存储抽象与安全、死代码清理）
- [x] Phase 3B：后端新增数据字典与系统参数模块 + SQL 升级/回滚/初始化脚本
- [x] Phase 4：前端认证/验证码/公钥对接 + 请求/路由守卫修复 + 真实业务页权限码接入 + 字典/参数管理页面（保留所有 Demo 页）
- [x] Phase 5：修复 `app.sh` + 新增 Docker/Compose/Nginx/CI/初始化脚本 + 同步 `README.md` 与 `AGENTS.md`
- [x] Phase 6：全量编译、测试、静态检查与最终交付验收
