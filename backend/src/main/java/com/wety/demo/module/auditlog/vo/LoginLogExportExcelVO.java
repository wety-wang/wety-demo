package com.wety.demo.module.auditlog.vo;

import cn.idev.excel.annotation.ExcelProperty;
import cn.idev.excel.annotation.write.style.ColumnWidth;
import org.apache.commons.lang3.StringUtils;

import java.text.SimpleDateFormat;

/**
 * 登录审计日志 Excel 导出模型。
 */
public class LoginLogExportExcelVO {

    @ExcelProperty("登录名")
    @ColumnWidth(16)
    private String accountLoginName;

    @ExcelProperty("用户姓名")
    @ColumnWidth(16)
    private String accountName;

    @ExcelProperty("所属部门")
    @ColumnWidth(18)
    private String deptName;

    @ExcelProperty("客户端IP")
    @ColumnWidth(26)
    private String clientIp;

    @ExcelProperty("结果")
    @ColumnWidth(10)
    private String result;

    @ExcelProperty("描述")
    @ColumnWidth(26)
    private String description;

    @ExcelProperty("登录时间")
    @ColumnWidth(20)
    private String operationTime;

    @ExcelProperty("退出时间")
    @ColumnWidth(20)
    private String logoutTime;

    public static LoginLogExportExcelVO from(LoginLogInfoVO vo) {
        SimpleDateFormat fmt = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        LoginLogExportExcelVO row = new LoginLogExportExcelVO();
        row.setAccountLoginName(vo.getAccountLoginName());
        row.setAccountName(vo.getAccountName());
        row.setDeptName(vo.getDeptName());
        row.setClientIp(formatClientIpWithLocation(vo));
        row.setResult(vo.getResult());
        row.setDescription(vo.getDescription());
        if (vo.getOperationTime() != null) {
            row.setOperationTime(fmt.format(vo.getOperationTime()));
        }
        if (vo.getLogoutTime() != null) {
            row.setLogoutTime(fmt.format(vo.getLogoutTime()));
        }
        return row;
    }

    public static String formatClientIpWithLocation(LoginLogInfoVO vo) {
        if (vo == null || StringUtils.isBlank(vo.getClientIp())) {
            return "";
        }
        String ip = vo.getClientIp().trim();
        if (StringUtils.isNotBlank(vo.getLoginLocation())) {
            return ip + " (" + vo.getLoginLocation().trim() + ")";
        }
        return ip;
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

    public String getLogoutTime() {
        return logoutTime;
    }

    public void setLogoutTime(String logoutTime) {
        this.logoutTime = logoutTime;
    }
}
