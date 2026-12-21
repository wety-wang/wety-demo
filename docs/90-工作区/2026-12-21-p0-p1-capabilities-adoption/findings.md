# 调研发现

## 现状核实

1. **后端技术栈与对象转换**：
   - 使用 JDK 21 + Spring Boot 3.5.16，**未使用 Lombok**，实体与 DTO/VO 均手写 getter/setter。
   - 因此引入 MapStruct 仅需 `org.mapstruct:mapstruct` + `org.mapstruct:mapstruct-processor`，无需 `lombok-mapstruct-binding`。
2. **Excel 工具与用户导入模板**：
   - `ExcelUtils` 基于 `cn.idev.excel:fastexcel:1.3.0`，已内置 `@Sensitive` 脱敏和 `ExcelFormulaNeutralizer`。
   - `OrgUserController#importTemplate` 导出 `OrgUserImportExcelVO`，`OrgUserService#importUsers` 识别 `statusLabel`（`"禁用"`/`"1"` vs 正常）及 `primaryDeptCode`（有效未删除部门编码）。
   - 为避开 Excel `createExplicitListConstraint` 超过 255 字符报错限制，需在选项字符总长超限时自动写入隐藏 Sheet 并用 `createFormulaListConstraint` 引用。
3. **通知公告与 XSS 防线**：
   - `SysNoticeAddDTO` 含 `title`（max 200）和 `content`（max 10000）。
   - 普通文本字段适合用 `@NoHtml` Bean Validation 拒绝对 HTML/脚本注入；公告正文若允许轻量排版，服务端入口采用 `Jsoup.clean(..., Safelist.relaxed())` 清洗更安全。
4. **登录审计与 IP 控制**：
   - `ClientIpSyncFilter` 结合 `HttpServletRequestUtil` 已完成可信代理 CIDR 提取。
   - `LoginAuditLogEntity` 目前无 `loginLocation` 字段；`LoginLogService#addAuditLog` 使用 `REQUIRES_NEW` 同步事务，只能采用 `ip2region` 离线内存查表，不能发外网 HTTP。
   - `SysConfig` 已有内置配置缓存（`sysConfig`），适合承载 `security.ip.whitelist` / `security.ip.blacklist`。
5. **SQL 一致性要求**：
   - `scripts/check-sql-sync.sh` 强制检查 `V<n>__*.sql` 与 `backend/deploy/sql/upgrade-v<n>-*.sql` 一一对应，且表/配置变更同步至 `init-db.sql`。
