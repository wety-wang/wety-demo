package com.wety.demo.module.common.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

/**
 * 登录请求参数载体。
 *
 * @author wety
 */
@Schema(description = "登录参数对象")
public class LoginDTO {

    /** 用户登录名。 */
    @NotBlank(message = "用户名不能为空")
    @Schema(description = "登录名", example = "admin")
    private String loginName;

    /** 用户登录密码（SM2 密文）。 */
    @NotBlank(message = "密码不能为空")
    @Schema(description = "登录密码", example = "1fed0533d4a52b1e2cdd53155a9a27ed")
    private String password;

    /** 图形验证码（开启登录验证码校验时必填）。 */
    @Schema(description = "验证码", example = "1234")
    private String checkCode;

    /** 无状态图形验证码标识（开启登录验证码校验时必填）。 */
    @Schema(description = "验证码标识", example = "e1a2b3c4d5e6")
    private String captchaKey;

    public String getLoginName() {
        return loginName;
    }

    public void setLoginName(String loginName) {
        this.loginName = loginName;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getCheckCode() {
        return checkCode;
    }

    public void setCheckCode(String checkCode) {
        this.checkCode = checkCode;
    }

    public String getCaptchaKey() {
        return captchaKey;
    }

    public void setCaptchaKey(String captchaKey) {
        this.captchaKey = captchaKey;
    }

    @Override
    public String toString() {
        return "LoginDTO{" +
                "loginName='" + loginName + '\'' +
                ", checkCode='" + checkCode + '\'' +
                ", captchaKey='" + captchaKey + '\'' +
                '}';
    }
}
