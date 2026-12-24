# 调研发现：登录会话与失败锁定策略现状

## 1. 现有配置引用点
- `application.yaml`：
  - `application.authentication.session.timeoutmillis`（默认 `1800000`）
  - `application.authentication.session.allow-concurrent`（默认 `false`）
  - `application.authentication.login-fail.max-attempts`（默认 `5`）
  - `application.authentication.login-fail.lock-minutes`（默认 `15`）
- 使用类：
  - `LoginService`（登录失败次数锁定、单端互踢/并发开关、新建会话 `expireTime`）
  - `AuthenticationCheckerImpl`（缓存/数据库会话超时判断、节流续期 `expireTime`）
  - `OnlineSessionService`（在线会话列表过滤、过期会话清理）
  - `CacheConfiguration` / `RedisCacheConfig`（初始化缓存管理器 TTL）

## 2. 动态配置关键约束
1. **模块单向依赖**：`demo-framework`（`CacheConfiguration`、`RedisCacheConfig`）不依赖 `demo-system`（`SysConfigService`），因此底层缓存容器不应强依赖数据库参数，动态策略判断放在 `demo-system` 层实时读取 `SysConfigService`。
2. **登录失败计数缓存 TTL**：原先 `CACHE_LOGIN_FAIL_COUNT` 仅存 `Integer` 且依赖固定 15 分钟 TTL 过期解锁；若页面将锁定时长改为 60 分钟，固定 15 分钟 TTL 会提前失效。改为在缓存中保存 `{failCount, lastFailTimeMillis}`，并将底层缓存容器兜底 TTL 调整为 `Math.max(lockMinutes, 1440)` 分钟，在 `LoginService` 内按动态 `lockMinutes` 判断锁定与窗口重置。
3. **安全边界**：上述 4 项认证策略属于后台安全配置，不下发到免登录的 `/bac/common/publicConfig`。
