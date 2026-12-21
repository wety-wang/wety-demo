# 进度记录

## 2026-12-21

1. 完成现状调研并建立工作区三件套。
2. `backend/pom.xml` 引入 `mapstruct:1.6.3`（无 Lombok 注解处理器配置）、`jsoup:1.22.2`、`ip2region:2.7.0`，并配置 `.xdb` 过滤豁免；下载 `v2.11.2` `ip2region.xdb` 到 `backend/src/main/resources/ip2region/ip2region.xdb`。
3. 新增 `V6__login_location_and_ip_rules.sql`、`upgrade-v6-login-location-and-ip-rules.sql` 并同步 `init-db.sql`；`./scripts/check-sql-sync.sh` 通过。
4. 落地 `SysNoticeConverter`、`OrgUserConverter`、`LoginLogConverter`，并在对应服务接入。
5. 落地 `@ExcelSelected`、`ExcelDropdownWriteHandler`（含 >250 字符隐藏 Sheet 自动降级）、扩展 `ExcelUtils`，在 `OrgUserImportExcelVO` 与 `OrgUserController#importTemplate` 接入。
6. 落地 `@NoHtml` / `NoHtmlValidator`、`HtmlSanitizer`（`SysNoticeService` 富文本清洗）、`IpLocationUtils`（修复非 IP 触发 DNS 解析风险，仅允许 IPv4/IPv6 字面量）、`LoginAuditLogEntity`/`LoginLogInfoVO`/`LoginLogExportExcelVO` 增加 `loginLocation`、`LoginService` IP 黑白名单拦截（复用 `HttpServletRequestUtil.matchesAnyRule`）。
7. 更新前端 `frontend/src/api/audit-log/login.ts` 与 `frontend/src/pages/audit-log/login-log/index.vue` 增加“登录地点”列。
8. 补充 `NoHtmlValidatorTest`、`IpLocationUtilsTest`、`ExcelUtilsTest`、`SysNoticeServiceTest`、`LoginServiceTest` 用例；后端 `mvn -B -f backend/pom.xml test` 共 166 项测试全部通过；前端 `pnpm --ignore-workspace run typecheck && pnpm --ignore-workspace run build` 通过。
9. 浏览器实测联调与跟进修复：
   - 确认 Flyway V6（`security.ip.whitelist`/`security.ip.blacklist`）、登录 IP 黑名单拦截、登录日志 `loginLocation` 落库与导出、用户导入模板下载、通知公告 `@NoHtml` 与富文本清洗均已真实生效。
   - 发现并修复 3 项前端问题：① [ProTableCard](file:///Users/wety/Documents/Projects/MyProjects/wety-demo/frontend/src/components/pro-table-card/index.vue) 旧列缓存吞掉代码中新增列的问题（现自动融合新增列至对应位置并默认显示）；② [login-log/index.vue](file:///Users/wety/Documents/Projects/MyProjects/wety-demo/frontend/src/pages/audit-log/login-log/index.vue) `ResultMap` 中 `'faild'` 拼写错误导致后端 `'fail'` 显示灰色文本问题；③ [notice-edit-modal/index.vue](file:///Users/wety/Documents/Projects/MyProjects/wety-demo/frontend/src/pages/system/notice/components/notice-edit-modal/index.vue) `handleOk` 缺少 `catch` 导致控制台抛出未捕获 Promise 异常的问题。
   - 重新构建前端并再次在浏览器不清空 `localStorage` 的情况下复验，确认 3 项修复全部生效。
10. 根据最新反馈二次微调：
   - 明确区分并统一登录 IP 黑名单（`"当前 IP 已被列入登录黑名单，禁止登录"` / 审计描述 `"客户端IP已被列入黑名单，禁止登录"`）与不在白名单（`"当前 IP 不在登录白名单内，禁止登录"` / 审计描述 `"客户端IP不在登录白名单内，禁止登录"`）的状态描述，同步让 [login.vue](file:///Users/wety/Documents/Projects/MyProjects/wety-demo/frontend/src/pages/common/login.vue) 警告条展示实际后端提示。
   - 移除 [login-log/index.vue](file:///Users/wety/Documents/Projects/MyProjects/wety-demo/frontend/src/pages/audit-log/login-log/index.vue) 及 [LoginLogExportExcelVO.java](file:///Users/wety/Documents/Projects/MyProjects/wety-demo/backend/src/main/java/com/wety/demo/module/auditlog/vo/LoginLogExportExcelVO.java) 中独立的“登录地点”列，统一在“客户端IP”后括号中拼接展示（如 `127.0.0.1 (内网IP)`）。
