package com.wety.demo.module.common.vo;

import io.swagger.v3.oas.annotations.media.Schema;

import java.io.Serializable;

/**
 * 免登录公开系统配置返回对象（仅包含允许未登录访问的白名单参数）。
 *
 * @author wety
 */
@Schema(name = "PublicConfigVO", description = "公开系统配置信息")
public class PublicConfigVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 系统展示名称。 */
    @Schema(description = "系统展示名称", example = "Wety Admin")
    private String siteName;

    /** 是否开启登录图形验证码校验。 */
    @Schema(description = "是否开启登录图形验证码校验", example = "true")
    private Boolean captchaEnabled;

    /** 用户密码最小长度限制。 */
    @Schema(description = "用户密码最小长度限制", example = "6")
    private Integer passwordMinLength;

    public PublicConfigVO() {
    }

    /**
     * 构造公开系统配置响应对象。
     *
     * @param siteName          系统展示名称
     * @param captchaEnabled    是否开启登录图形验证码校验
     * @param passwordMinLength 用户密码最小长度限制
     */
    public PublicConfigVO(String siteName, Boolean captchaEnabled, Integer passwordMinLength) {
        this.siteName = siteName;
        this.captchaEnabled = captchaEnabled;
        this.passwordMinLength = passwordMinLength;
    }

    public String getSiteName() {
        return siteName;
    }

    public void setSiteName(String siteName) {
        this.siteName = siteName;
    }

    public Boolean getCaptchaEnabled() {
        return captchaEnabled;
    }

    public void setCaptchaEnabled(Boolean captchaEnabled) {
        this.captchaEnabled = captchaEnabled;
    }

    public Integer getPasswordMinLength() {
        return passwordMinLength;
    }

    public void setPasswordMinLength(Integer passwordMinLength) {
        this.passwordMinLength = passwordMinLength;
    }
}
