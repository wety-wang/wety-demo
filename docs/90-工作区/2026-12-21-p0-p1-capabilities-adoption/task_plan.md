# P0 与 P1 能力借鉴实施计划

## 目标

结合对 `remi-top` 开源项目与当前 `wety-demo` 底座的对比评估结论，在不破坏现有架构、规范与安全基线的前提下，按最小改动原则实施 P0 与 P1 共 4 项高价值改进：

1. **P0-1 MapStruct 编译期对象转换**：引入 MapStruct（无 Lombok 纯 Java 21 配置），落地代表性模块转换器并显式保护主键与审计字段。
2. **P0-2 Excel 模板动态下拉数据验证**：基于现有 `FastExcel` 增加 `@ExcelSelected` 与 `ExcelDropdownWriteHandler`（支持超过 250 字符自动降级隐藏 Sheet 引用），打通用户导入模板状态下拉与部门编码动态下拉。
3. **P1-1 XSS 输入防线**：增加 `@NoHtml` Bean Validation 校验器防普通文本注入；对站内通知/公告正文引入 `jsoup` 白名单 HTML 清洗，并完善后端单测。
4. **P1-2 离线 IP 归属地与 IP 访问规则**：引入 `ip2region` 离线 XDB 库为登录日志补充 `loginLocation`（含 Flyway `V6` + `deploy/sql/upgrade-v6` + `init-db.sql` 同步 + 前端登录日志展示）；基于 `SysConfig` 内置参数实现登录 IP 黑白名单 CIDR 校验。

## 执行步骤

- [x] 调研现状、验证依赖可用性并建立工作区文档
- [x] 配置 Maven 依赖（`mapstruct`、`jsoup`、`ip2region`）与内置 `ip2region.xdb` 资源、新增 Flyway `V6` 与 `deploy/sql` 迁移脚本
- [x] 实施 MapStruct 转换器并在核心模块落地
- [x] 实施 Excel 下拉校验注解、隐藏 Sheet 降级处理器及用户导入模板接入
- [x] 实施 `@NoHtml` 校验、`SysNotice` 富文本清洗、登录 `loginLocation` 解析与 IP 黑白名单控制
- [x] 更新前端登录日志展示、补齐单元测试并执行后端测试、SQL 同步校验及前端类型检查/构建
