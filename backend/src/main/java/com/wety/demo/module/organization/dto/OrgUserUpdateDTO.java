package com.wety.demo.module.organization.dto;

import com.wety.demo.core.validation.NoHtml;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * 修改用户参数。
 */
@Schema(name = "OrgUserUpdateDTO", description = "修改用户参数")
public class OrgUserUpdateDTO {

    /** 账号业务编码。 */
    @NotBlank(message = "用户编码不能为空")
    @Size(max = 40, message = "用户编码长度不能超过40")
    @Schema(description = "账号业务编码", requiredMode = Schema.RequiredMode.REQUIRED)
    private String code;

    /** 姓名。 */
    @NotBlank(message = "用户姓名不能为空")
    @Size(max = 64, message = "用户姓名长度不能超过64")
    @NoHtml(message = "用户姓名不能包含 HTML 标签或脚本")
    @Schema(description = "用户姓名", requiredMode = Schema.RequiredMode.REQUIRED)
    private String userName;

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

    /** 关联岗位编码列表（全量覆盖）。 */
    @Schema(description = "关联岗位编码列表（全量覆盖）")
    private List<String> positionCodes;

    /** 关联角色编码列表（全量覆盖）。 */
    @Schema(description = "关联角色编码列表（全量覆盖）")
    private List<String> roleCodes;

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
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

    @Override
    public String toString() {
        return "OrgUserUpdateDTO{" +
                "code='" + code + '\'' +
                ", userName='" + userName + '\'' +
                ", primaryDeptCode='" + primaryDeptCode + '\'' +
                '}';
    }
}
