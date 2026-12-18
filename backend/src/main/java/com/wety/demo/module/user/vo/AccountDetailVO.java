package com.wety.demo.module.user.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.wety.demo.common.entity.AccountEntity;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.Date;
import java.util.List;

/**
 * 账户详细信息 VO。
 *
 * @author wety
 */
@Schema(description = "账户详细信息")
public class AccountDetailVO {

    /** 账号业务编码。 */
    @Schema(description = "账户唯一识别，修改操作时必须带着")
    private String code;

    /** 登录名。 */
    @Schema(description = "登录名")
    private String loginName;

    /** 用户姓名。 */
    @Schema(description = "用户姓名")
    private String userName;

    /** 邮箱地址。 */
    @Schema(description = "邮箱地址")
    private String email;

    /** 手机号。 */
    @Schema(description = "手机号")
    private String phoneNumber;

    /** 账户类型：admin 表示系统管理员，normal 表示普通账户。 */
    @Schema(description = "账户类型:admin表示系统管理员；normal表示普通账户")
    private String type;

    /** 是否内置超级管理员：1-是，0-否。 */
    @Schema(description = "是否内置超级管理员：1-是，0-否")
    private Integer superAdmin;

    /** 主部门业务编码。 */
    @Schema(description = "主部门编码")
    private String primaryDeptCode;

    /** 主部门名称。 */
    @Schema(description = "主部门名称")
    private String primaryDeptName;

    /** 创建时间。 */
    @Schema(description = "创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;

    @Schema(description = "用户角色名（用逗号分割）")
    private String roleNames;

    @Schema(description = "角色Code列表")
    private List<String> roleCodes;

    @Schema(description = "用户权限列表")
    private List<String> permissionCodes;

    @Schema(description = "是否拥有全部数据权限")
    private Boolean allDataScope;

    @Schema(description = "当前账号可分配的数据权限范围编码列表")
    private List<Integer> assignableDataScopes;

    @Schema(description = "当前账号数据权限允许访问的部门编码列表")
    private List<String> allowedDeptCodes;

    public AccountDetailVO(AccountEntity entity) {
        this.code = entity.getCode();
        this.loginName = entity.getLoginName();
        this.userName = entity.getUserName();
        this.email = entity.getEmail();
        this.phoneNumber = entity.getPhoneNumber();
        this.type = entity.getType();
        this.superAdmin = entity.getSuperAdmin();
        this.primaryDeptCode = entity.getPrimaryDeptCode();
        this.createTime = entity.getCreateTime();
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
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

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public void setPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public Integer getSuperAdmin() {
        return superAdmin;
    }

    public void setSuperAdmin(Integer superAdmin) {
        this.superAdmin = superAdmin;
    }

    public String getPrimaryDeptCode() {
        return primaryDeptCode;
    }

    public void setPrimaryDeptCode(String primaryDeptCode) {
        this.primaryDeptCode = primaryDeptCode;
    }

    public String getPrimaryDeptName() {
        return primaryDeptName;
    }

    public void setPrimaryDeptName(String primaryDeptName) {
        this.primaryDeptName = primaryDeptName;
    }

    public Date getCreateTime() {
        return createTime;
    }

    public void setCreateTime(Date createTime) {
        this.createTime = createTime;
    }

    public String getRoleNames() {
        return roleNames;
    }

    public void setRoleNames(String roleNames) {
        this.roleNames = roleNames;
    }

    public List<String> getRoleCodes() {
        return roleCodes;
    }

    public void setRoleCodes(List<String> roleCodes) {
        this.roleCodes = roleCodes;
    }

    public List<String> getPermissionCodes() {
        return permissionCodes;
    }

    public void setPermissionCodes(List<String> permissionCodes) {
        this.permissionCodes = permissionCodes;
    }

    public Boolean getAllDataScope() {
        return allDataScope;
    }

    public void setAllDataScope(Boolean allDataScope) {
        this.allDataScope = allDataScope;
    }

    public List<Integer> getAssignableDataScopes() {
        return assignableDataScopes;
    }

    public void setAssignableDataScopes(List<Integer> assignableDataScopes) {
        this.assignableDataScopes = assignableDataScopes;
    }

    public List<String> getAllowedDeptCodes() {
        return allowedDeptCodes;
    }

    public void setAllowedDeptCodes(List<String> allowedDeptCodes) {
        this.allowedDeptCodes = allowedDeptCodes;
    }

    @Override
    public String toString() {
        return "AccountDetailVO{" +
                "code='" + code + '\'' +
                ", loginName='" + loginName + '\'' +
                ", userName='" + userName + '\'' +
                ", type='" + type + '\'' +
                ", superAdmin=" + superAdmin +
                ", primaryDeptCode='" + primaryDeptCode + '\'' +
                ", primaryDeptName='" + primaryDeptName + '\'' +
                ", roleNames='" + roleNames + '\'' +
                ", roleCodes=" + roleCodes +
                ", permissionCodes=" + permissionCodes +
                '}';
    }
}
