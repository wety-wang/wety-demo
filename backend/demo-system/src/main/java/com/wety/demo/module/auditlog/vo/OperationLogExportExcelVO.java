package com.wety.demo.module.auditlog.vo;

import cn.idev.excel.annotation.ExcelProperty;
import cn.idev.excel.annotation.write.style.ColumnWidth;

import java.text.SimpleDateFormat;

/**
 * 操作审计日志 Excel 导出模型。
 */
public class OperationLogExportExcelVO {

    @ExcelProperty("所属模块")
    @ColumnWidth(18)
    private String modelName;

    @ExcelProperty("操作类型")
    @ColumnWidth(12)
    private String operationType;

    @ExcelProperty("请求路径")
    @ColumnWidth(28)
    private String path;

    @ExcelProperty("操作人登录名")
    @ColumnWidth(16)
    private String accountLoginName;

    @ExcelProperty("操作人姓名")
    @ColumnWidth(16)
    private String accountName;

    @ExcelProperty("所属部门")
    @ColumnWidth(18)
    private String deptName;

    @ExcelProperty("客户端IP")
    @ColumnWidth(16)
    private String clientIp;

    @ExcelProperty("结果")
    @ColumnWidth(10)
    private String result;

    @ExcelProperty("失败原因")
    @ColumnWidth(32)
    private String failReason;

    @ExcelProperty("耗时(ms)")
    @ColumnWidth(12)
    private Long durationMs;

    @ExcelProperty("操作描述")
    @ColumnWidth(32)
    private String description;

    @ExcelProperty("操作时间")
    @ColumnWidth(20)
    private String operationTime;

    public static OperationLogExportExcelVO from(OperationLogInfoVO vo) {
        OperationLogExportExcelVO row = new OperationLogExportExcelVO();
        row.setModelName(vo.getModelName());
        row.setOperationType(vo.getOperationType());
        row.setPath(vo.getPath());
        row.setAccountLoginName(vo.getAccountLoginName());
        row.setAccountName(vo.getAccountName());
        row.setDeptName(vo.getDeptName());
        row.setClientIp(vo.getClientIp());
        row.setResult(vo.getResult());
        row.setFailReason(vo.getFailReason());
        row.setDurationMs(vo.getDurationMs());
        row.setDescription(vo.getDescription());
        if (vo.getOperationTime() != null) {
            row.setOperationTime(new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(vo.getOperationTime()));
        }
        return row;
    }

    public String getModelName() {
        return modelName;
    }

    public void setModelName(String modelName) {
        this.modelName = modelName;
    }

    public String getOperationType() {
        return operationType;
    }

    public void setOperationType(String operationType) {
        this.operationType = operationType;
    }

    public String getPath() {
        return path;
    }

    public void setPath(String path) {
        this.path = path;
    }

    public String getAccountLoginName() {
        return accountLoginName;
    }

    public void setAccountLoginName(String accountLoginName) {
        this.accountLoginName = accountLoginName;
    }

    public String getAccountName() {
        return accountName;
    }

    public void setAccountName(String accountName) {
        this.accountName = accountName;
    }

    public String getDeptName() {
        return deptName;
    }

    public void setDeptName(String deptName) {
        this.deptName = deptName;
    }

    public String getClientIp() {
        return clientIp;
    }

    public void setClientIp(String clientIp) {
        this.clientIp = clientIp;
    }

    public String getResult() {
        return result;
    }

    public void setResult(String result) {
        this.result = result;
    }

    public String getFailReason() {
        return failReason;
    }

    public void setFailReason(String failReason) {
        this.failReason = failReason;
    }

    public Long getDurationMs() {
        return durationMs;
    }

    public void setDurationMs(Long durationMs) {
        this.durationMs = durationMs;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getOperationTime() {
        return operationTime;
    }

    public void setOperationTime(String operationTime) {
        this.operationTime = operationTime;
    }
}
