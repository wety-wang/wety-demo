package com.wety.demo.module.organization.vo;

import cn.idev.excel.annotation.ExcelProperty;
import cn.idev.excel.annotation.write.style.ColumnWidth;
import com.wety.demo.common.sensitive.Sensitive;
import com.wety.demo.common.sensitive.SensitiveType;

import java.text.SimpleDateFormat;
import java.util.List;

/**
 * 组织架构用户 Excel 导出模型。
 */
public class OrgUserExportExcelVO {

    @ExcelProperty("登录名")
    @ColumnWidth(18)
    private String loginName;

    @ExcelProperty("用户姓名")
    @ColumnWidth(16)
    private String userName;

    @ExcelProperty("主部门")
    @ColumnWidth(20)
    private String primaryDeptName;

    @ExcelProperty("岗位")
    @ColumnWidth(22)
    private String positionNames;

    @ExcelProperty("角色")
    @ColumnWidth(22)
    private String roleNames;

    @ExcelProperty("手机号")
    @ColumnWidth(16)
    @Sensitive(type = SensitiveType.PHONE)
    private String phoneNumber;

    @ExcelProperty("邮箱")
    @ColumnWidth(24)
    @Sensitive(type = SensitiveType.EMAIL)
    private String email;

    @ExcelProperty("状态")
    @ColumnWidth(10)
    private String statusLabel;

    @ExcelProperty("创建时间")
    @ColumnWidth(20)
    private String createTime;

    public OrgUserExportExcelVO() {
    }

    public static OrgUserExportExcelVO from(OrgUserInfoVO vo, String statusLabel) {
        OrgUserExportExcelVO row = new OrgUserExportExcelVO();
        row.setLoginName(vo.getLoginName());
        row.setUserName(vo.getUserName());
        row.setPrimaryDeptName(vo.getPrimaryDeptName());
        row.setPositionNames(joinList(vo.getPositionNames()));
        row.setRoleNames(joinList(vo.getRoleNames()));
        row.setPhoneNumber(vo.getPhoneNumber());
        row.setEmail(vo.getEmail());
        row.setStatusLabel(statusLabel);
        if (vo.getCreateTime() != null) {
            row.setCreateTime(new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(vo.getCreateTime()));
        }
        return row;
    }

    private static String joinList(List<String> items) {
        return items == null || items.isEmpty() ? "" : String.join("、", items);
    }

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

    public String getPrimaryDeptName() {
        return primaryDeptName;
    }

    public void setPrimaryDeptName(String primaryDeptName) {
        this.primaryDeptName = primaryDeptName;
    }

    public String getPositionNames() {
        return positionNames;
    }

    public void setPositionNames(String positionNames) {
        this.positionNames = positionNames;
    }

    public String getRoleNames() {
        return roleNames;
    }

    public void setRoleNames(String roleNames) {
        this.roleNames = roleNames;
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

    public String getCreateTime() {
        return createTime;
    }

    public void setCreateTime(String createTime) {
        this.createTime = createTime;
    }
}
