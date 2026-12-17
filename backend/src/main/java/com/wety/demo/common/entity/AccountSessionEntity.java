package com.wety.demo.common.entity;

import io.swagger.v3.oas.annotations.media.Schema;

import jakarta.persistence.*;
import java.io.Serializable;
import java.util.Date;

/**
 * @author wety
 */
@Entity
@Table(name = "account_session")
@Schema(description = "账户session表")
public class AccountSessionEntity implements Serializable {

    private static final long serialVersionUID = 4302951311905097306L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Schema(description = "数据主键")
    private Long id;

    @Column(name = "code", length = 40)
    @Schema(description = "会话业务唯一标识")
    private String code;

    @Column(name = "account_code")
    @Schema(description = "账户唯一识别")
    private String accountCode;

    @Column(name = "login_name", length = 100)
    @Schema(description = "登录账号名")
    private String loginName;

    @Column(name = "user_name", length = 100)
    @Schema(description = "用户姓名")
    private String userName;

    @Column(name = "token")
    @Schema(description = "token uuid")
    private String token;

    @Column(name = "login_ip", length = 64)
    @Schema(description = "登录客户端IP")
    private String loginIp;

    @Column(name = "browser", length = 100)
    @Schema(description = "浏览器标识")
    private String browser;

    @Column(name = "os", length = 100)
    @Schema(description = "操作系统标识")
    private String os;

    @Column(name = "login_time")
    @Schema(description = "登录时间")
    private Date loginTime;

    @Column(name = "expire_time")
    @Schema(description = "会话过期时间")
    private Date expireTime;

    @Column(name = "create_time")
    private Date createTime;

    @Column(name = "update_time")
    private Date updateTime;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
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

    public String getToken() {
        return token;
    }

    public void setToken(String token) {
        this.token = token;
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

    public Date getExpireTime() {
        return expireTime;
    }

    public void setExpireTime(Date expireTime) {
        this.expireTime = expireTime;
    }

    public Date getCreateTime() {
        return createTime;
    }

    public void setCreateTime(Date createTime) {
        this.createTime = createTime;
    }

    public Date getUpdateTime() {
        return updateTime;
    }

    public void setUpdateTime(Date updateTime) {
        this.updateTime = updateTime;
    }
}
