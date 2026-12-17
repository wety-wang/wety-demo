# 调研与技术发现

## 实施过程中发现并修复的关键细节

1. **JDK 21 运行时匹配**：本机默认 `java` 为 JDK 17，而项目编译目标为 JDK 21（class version 65），执行 Maven 测试需显式指定 `JAVA_HOME=$(/usr/libexec/java_home -v 21)`。
2. **脱敏与编辑回写冲突预防**：前端 `user-edit-modal` 原先直接复用分页列表行数据填充 `email` 和 `phoneNumber`。为避免列表脱敏后保存回写掩码，已将 `user-edit-modal` 改为调用 `/bac/org/user/query` 获取详情，并在 `OrgUserController.query` 中仅对具备 `101-03-03` 编辑权限的操作人临时放行 `SensitiveContext`（且在 `AppThreadLocalCleanFilter` 的 `finally` 中强制清理）。
3. **用户状态变更缓存穿透修复**：原 `OrgUserService` 在删除、禁用、重置密码时仅删除了数据库 `account_session`，未淘汰 `authSession` 缓存。通过 `OnlineSessionService.invalidateByAccountCode` 统一先逐一淘汰缓存再删库。
4. **SSE 鉴权安全合规**：`AGENTS.md` 禁止在 URL Query 传递认证凭据，因此前端 `NoticeBell` 组件采用 `fetch()` 携带 `Authorization: Bearer <token>` 读取 `ReadableStream` SSE 事件，后端 `GlobalResponseBodyAdvice` 排除 `ResponseBodyEmitter` 以透传 `SseEmitter`。
5. **定时任务安全白名单**：调度器仅允许调度实现 `ScheduledJobHandler` 且方法标注 `@ScheduledJobMethod` 的受控 Spring Bean，杜绝任意类/方法反射执行风险。
6. **Redis 开关非侵入兼容**：默认 `application.cache.type=caffeine`，并显式关闭 `management.health.redis.enabled` 与 `spring.data.redis.repositories.enabled`，确保未部署 Redis 时应用与 `/actuator/health` 正常启动。
