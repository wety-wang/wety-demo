# 任务计划：操作日志失败原因展示

## 目标
在操作日志中采集、存储、导出并在列表“失败”标签上通过鼠标悬停 Tooltip 展示具体的操作失败原因。

## 实施步骤
1. **数据库与迁移脚本**：在 `operation_audit_log` 表新增 `fail_reason` 字段，新增 Flyway `V8` 脚本、`deploy/sql/upgrade-v8` 与 `rollback-v8` 脚本，并同步更新 `init-db.sql`。
2. **后端异常采集与透传**：在 `UserOperationLogAop` 捕获执行异常提取失败原因并原样抛出；扩展 `OperationLogRecord`、`OperationLogAddDTO`、`OperationAuditLogEntity`、`OperationLogInfoVO`、`OperationLogExportExcelVO` 及 `OperationLogService`（含长度截断与 Excel 导出列）。
3. **前端 Tooltip 展示**：在 `OperationLogInfoVO` 补充 `failReason` 类型；在 `operation-log/index.vue` 的“操作结果”列为存在 `failReason` 的失败 `Tag` 包裹 `Tooltip`。
4. **测试与校验**：补充 `UserOperationLogAopTest` 与 `OperationLogServiceTest` 单测，执行 `check-sql-sync.sh`、后端 Maven 测试及前端 typecheck / build / lint。
