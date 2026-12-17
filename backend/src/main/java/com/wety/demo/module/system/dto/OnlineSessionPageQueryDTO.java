package com.wety.demo.module.system.dto;

import com.wety.demo.common.dto.PageableDTO;
import com.wety.demo.common.jpa.CriteriaExpression;
import com.wety.demo.common.jpa.CriteriaQueryObject;
import com.wety.demo.common.jpa.ExpressionType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;

import java.util.Date;

/**
 * 在线会话分页查询参数。
 */
@Schema(name = "OnlineSessionPageQueryDTO", description = "在线会话分页查询参数")
public class OnlineSessionPageQueryDTO extends PageableDTO implements CriteriaQueryObject {

    /** 登录名模糊搜索。 */
    @Size(max = 100, message = "登录名长度不能超过100")
    @CriteriaExpression(expressionType = ExpressionType.LIKE)
    @Schema(description = "登录名模糊搜索")
    private String loginName;

    /** 用户姓名模糊搜索。 */
    @Size(max = 100, message = "用户姓名长度不能超过100")
    @CriteriaExpression(expressionType = ExpressionType.LIKE)
    @Schema(description = "用户姓名模糊搜索")
    private String userName;

    /** 客户端 IP 模糊搜索。 */
    @Size(max = 64, message = "登录IP长度不能超过64")
    @CriteriaExpression(expressionType = ExpressionType.LIKE)
    @Schema(description = "登录IP模糊搜索")
    private String loginIp;

    /** 活跃会话时间下限（服务层自动填充为当前时间减去超时时长）。 */
    @CriteriaExpression(expressionType = ExpressionType.GREATER_THAN_EQUAL, propertyName = "updateTime")
    @Schema(hidden = true)
    private Date activeSince;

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

    public String getLoginIp() {
        return loginIp;
    }

    public void setLoginIp(String loginIp) {
        this.loginIp = loginIp;
    }

    public Date getActiveSince() {
        return activeSince;
    }

    public void setActiveSince(Date activeSince) {
        this.activeSince = activeSince;
    }
}
