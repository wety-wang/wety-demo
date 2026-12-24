# 调研发现：操作日志失败原因展示

## 现状分析
1. **后端采集缺失**：`UserOperationLogAop#userOperationLogAround` 目前仅通过 `boolean exception` 判断成功/失败并写入 `result = success/fail`，未捕获异常对象与错误消息。
2. **表结构与模型缺失**：`operation_audit_log` 表及 `OperationAuditLogEntity`、`OperationLogRecord`、`OperationLogAddDTO`、`OperationLogInfoVO`、`OperationLogExportExcelVO` 均无 `fail_reason` / `failReason` 字段。
3. **前端渲染**：`frontend/src/pages/audit-log/operation-log/index.vue` 的“操作结果”列仅渲染 `Tag`，`ant-design-vue`（4.2.6）自带 `Tooltip` 组件（默认深色气泡，符合参考图样式）。

## 设计要点
- `UserOperationLogAop` 中通过 `catch (Throwable ex)` 提取失败原因后原样抛出，确保 `GlobalExceptionHandler` 逻辑与返回完全不受影响。
- `CustomException` 优先取 `ex.getMessage()`（空白兜底 `"业务处理失败"`）；其他异常依次尝试 `ex.getMessage()`、`ex.getCause().getMessage()` 与 `ex.getClass().getSimpleName()`。
- `OperationLogService#persistOperationLog` 对 `failReason` 做 `MAX_FAIL_REASON_LENGTH = 1000` 截断，与数据库 `varchar(1000)` 对齐。
- 前端仅当 `result === 'fail'` 且 `record.failReason` 非空时包裹 `Tooltip`，避免历史数据出现空提示框。
