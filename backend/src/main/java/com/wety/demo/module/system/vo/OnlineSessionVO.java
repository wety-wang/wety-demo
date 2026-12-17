package com.wety.demo.module.system.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.wety.demo.common.entity.AccountSessionEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import org.apache.commons.lang3.StringUtils;

import java.util.Date;

/**
 * 在线会话展示 VO（隐藏真实 Bearer Token，仅返回会话业务编码与脱敏 Token）。
 */
@Schema(name = "OnlineSessionVO", description = "在线会话信息")
public class OnlineSessionVO {

    /** 会话业务编码（用于强制下线操作，避免暴露真实 Token）。 */
    @Schema(description = "会话业务编码")
    private String code;

    /** 账号业务编码。 */
    @Schema(description = "账号业务编码")
    private String accountCode;

    /** 登录账号名。 */
    @Schema(description = "登录名")
    private String loginName;

    /** 用户姓名。 */
    @Schema(description = "用户姓名")
    private String userName;

    /** 脱敏后的 Token 摘要。 */
    @Schema(description = "脱敏Token摘要")
    private String maskedToken;

    /** 登录客户端 IP。 */
    @Schema(description = "登录IP")
    private String loginIp;

    /** 浏览器信息。 */
    @Schema(description = "浏览器")
    private String browser;

    /** 操作系统信息。 */
    @Schema(description = "操作系统")
    private String os;

    /** 登录时间。 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @Schema(description = "登录时间")
    private Date loginTime;

    /** 最后活跃时间。 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @Schema(description = "最后活跃时间")
    private Date updateTime;

    /** 预计过期时间。 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @Schema(description = "预计过期时间")
    private Date expireTime;

    /** 是否当前请求所在会话。 */
    @Schema(description = "是否当前会话")
    private boolean current;

    public OnlineSessionVO() {
    }

    public OnlineSessionVO(AccountSessionEntity entity, String currentToken) {
        this.code = StringUtils.defaultIfBlank(entity.getCode(), String.valueOf(entity.getId()));
        this.accountCode = entity.getAccountCode();
        this.loginName = entity.getLoginName();
        this.userName = entity.getUserName();
        this.maskedToken = maskToken(entity.getToken());
        this.loginIp = entity.getLoginIp();
        this.browser = entity.getBrowser();
        this.os = entity.getOs();
        this.loginTime = entity.getLoginTime() != null ? entity.getLoginTime() : entity.getCreateTime();
        this.updateTime = entity.getUpdateTime();
        this.expireTime = entity.getExpireTime();
        this.current = StringUtils.isNotBlank(currentToken) && currentToken.equals(entity.getToken());
    }

    private String maskToken(String token) {
        if (StringUtils.isBlank(token)) {
            return "";
        }
        String trimmed = token.trim();
        if (trimmed.length() <= 8) {
            return "****";
        }
        return trimmed.substring(0, 4) + "****" + trimmed.substring(trimmed.length() - 4);
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getAccountCode() {
        return accountCode;
    }

    public void setAccountCode(String accountCode) {
        this.accountCode = accountCode;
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

    public String getMaskedToken() {
        return maskedToken;
    }

    public void setMaskedToken(String maskedToken) {
        this.maskedToken = maskedToken;
    }

    public String getLoginIp() {
        return loginIp;
    }

    public void setLoginIp(String loginIp) {
        this.loginIp = loginIp;
    }

    public String getBrowser() {
        return browser;
    }

    public void setBrowser(String browser) {
        this.browser = browser;
    }

    public String getOs() {
        return os;
    }

    public void setOs(String os) {
        this.os = os;
    }

    public Date getLoginTime() {
        return loginTime;
    }

    public void setLoginTime(Date loginTime) {
        this.loginTime = loginTime;
    }

    public Date getUpdateTime() {
        return updateTime;
    }

    public void setUpdateTime(Date updateTime) {
        this.updateTime = updateTime;
    }

    public Date getExpireTime() {
        return expireTime;
    }

    public void setExpireTime(Date expireTime) {
        this.expireTime = expireTime;
    }

    public boolean isCurrent() {
        return current;
    }

    public void setCurrent(boolean current) {
        this.current = current;
    }
}
