package com.wety.demo.module.organization.dto;

import cn.idev.excel.annotation.ExcelProperty;
import cn.idev.excel.annotation.write.style.ColumnWidth;
import com.wety.demo.common.excel.ExcelSelected;

/**
 * 组织架构用户 Excel 导入行模型。
 */
public class OrgUserImportExcelVO {

    @ExcelProperty("登录名*")
    @ColumnWidth(18)
    private String loginName;

    @ExcelProperty("用户姓名*")
    @ColumnWidth(16)
    private String userName;

    @ExcelProperty("初始密码*")
    @ColumnWidth(18)
    private String password;

    @ExcelProperty("主部门编码*")
    @ColumnWidth(20)
    private String primaryDeptCode;

    @ExcelProperty("手机号")
    @ColumnWidth(16)
    private String phoneNumber;

    @ExcelProperty("邮箱")
    @ColumnWidth(24)
    private String email;

    @ExcelProperty("状态(正常/禁用)")
    @ColumnWidth(16)
    @ExcelSelected(source = {"正常", "禁用"}, promptTitle = "状态选择", promptContent = "请选择“正常”或“禁用”")
    private String statusLabel;

    public String getLoginName() {
        return loginName;
    }

    public void setLoginName(String loginName) {
        this.loginName = loginName;
    }

    public String getUserName() {
        return userName;
    }

    public void setUserName(String userName) {
        this.userName = userName;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getPrimaryDeptCode() {
        return primaryDeptCode;
    }

    public void setPrimaryDeptCode(String primaryDeptCode) {
        this.primaryDeptCode = primaryDeptCode;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public void setPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getStatusLabel() {
        return statusLabel;
    }

    public void setStatusLabel(String statusLabel) {
        this.statusLabel = statusLabel;
    }
}
