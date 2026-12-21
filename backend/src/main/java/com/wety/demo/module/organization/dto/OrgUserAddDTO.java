package com.wety.demo.module.organization.dto;

import com.wety.demo.core.validation.NoHtml;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * 新增用户参数。
 */
@Schema(name = "OrgUserAddDTO", description = "新增用户参数")
public class OrgUserAddDTO {

    /** 登录名（全局唯一）。 */
    @NotBlank(message = "登录名不能为空")
    @Size(max = 64, message = "登录名长度不能超过64")
    @NoHtml(message = "登录名不能包含 HTML 标签或脚本")
    @Schema(description = "登录名", requiredMode = Schema.RequiredMode.REQUIRED)
    private String loginName;

    /** 姓名。 */
    @NotBlank(message = "用户姓名不能为空")
    @Size(max = 64, message = "用户姓名长度不能超过64")
    @NoHtml(message = "用户姓名不能包含 HTML 标签或脚本")
    @Schema(description = "用户姓名", requiredMode = Schema.RequiredMode.REQUIRED)
    private String userName;

    /** 密码（前端 SM2 加密传入，后端解密后 BCrypt 存储）。 */
    @NotBlank(message = "密码不能为空")
    @Schema(description = "密码（SM2加密）", requiredMode = Schema.RequiredMode.REQUIRED)
    private String password;

    /** 邮箱。 */
    @Size(max = 100, message = "邮箱长度不能超过100")
    @Schema(description = "邮箱")
    private String email;

    /** 手机号。 */
    @Size(max = 32, message = "手机号长度不能超过32")
    @Schema(description = "手机号")
    private String phoneNumber;

    /** 主部门编码。 */
    @NotBlank(message = "主部门编码不能为空")
    @Size(max = 40, message = "主部门编码长度不能超过40")
    @Schema(description = "主部门编码", requiredMode = Schema.RequiredMode.REQUIRED)
    private String primaryDeptCode;

    /** 关联岗位编码列表。 */
    @Schema(description = "关联岗位编码列表")
    private List<String> positionCodes;

    /** 关联角色编码列表。 */
    @Schema(description = "关联角色编码列表")
    private List<String> roleCodes;

    /** 初始状态：0-启用（默认），1-禁用。 */
    @Schema(description = "初始状态：0-启用（默认），1-禁用")
    private Integer disabled;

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

    public String getPrimaryDeptCode() {
        return primaryDeptCode;
    }

    public void setPrimaryDeptCode(String primaryDeptCode) {
        this.primaryDeptCode = primaryDeptCode;
    }

    public List<String> getPositionCodes() {
        return positionCodes;
    }

    public void setPositionCodes(List<String> positionCodes) {
        this.positionCodes = positionCodes;
    }

    public List<String> getRoleCodes() {
        return roleCodes;
    }

    public void setRoleCodes(List<String> roleCodes) {
        this.roleCodes = roleCodes;
    }

    public Integer getDisabled() {
        return disabled;
    }

    public void setDisabled(Integer disabled) {
        this.disabled = disabled;
    }

    @Override
    public String toString() {
        // 不输出 password，避免日志泄露敏感信息
        return "OrgUserAddDTO{" +
                "loginName='" + loginName + '\'' +
                ", userName='" + userName + '\'' +
                ", primaryDeptCode='" + primaryDeptCode + '\'' +
                ", disabled=" + disabled +
                '}';
    }
}
