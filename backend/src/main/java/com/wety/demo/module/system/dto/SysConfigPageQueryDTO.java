package com.wety.demo.module.system.dto;

import com.wety.demo.common.constant.GlobalConst;
import com.wety.demo.common.dto.PageableDTO;
import com.wety.demo.common.jpa.CriteriaExpression;
import com.wety.demo.common.jpa.CriteriaQueryObject;
import com.wety.demo.common.jpa.ExpressionType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

/**
 * 系统参数配置分页查询参数。
 */
@Schema(name = "SysConfigPageQueryDTO", description = "系统参数配置分页查询参数")
public class SysConfigPageQueryDTO extends PageableDTO implements CriteriaQueryObject {

    /** 参数键名模糊搜索。 */
    @Size(max = 100, message = "参数键名长度不能超过100")
    @CriteriaExpression(expressionType = ExpressionType.LIKE)
    @Schema(description = "参数键名模糊搜索")
    private String configKey;

    /** 参数名称模糊搜索。 */
    @Size(max = 100, message = "参数名称长度不能超过100")
    @CriteriaExpression(expressionType = ExpressionType.LIKE)
    @Schema(description = "参数名称模糊搜索")
    private String configName;

    /** 参数类型筛选：STRING/NUMBER/BOOLEAN/JSON。 */
    @Size(max = 32, message = "参数类型长度不能超过32")
    @CriteriaExpression(expressionType = ExpressionType.EQUAL)
    @Schema(description = "参数类型：STRING/NUMBER/BOOLEAN/JSON")
    private String configType;

    /** 是否内置筛选：1-是，0-否。 */
    @Min(value = 0, message = "内置标识只能为0或1")
    @Max(value = 1, message = "内置标识只能为0或1")
    @CriteriaExpression(expressionType = ExpressionType.EQUAL)
    @Schema(description = "是否系统内置：1-是，0-否")
    private Integer builtIn;

    /** 软删除过滤条件（服务层强制设为未删除）。 */
    @CriteriaExpression(expressionType = ExpressionType.EQUAL)
    @Schema(hidden = true)
    private Integer deleted = GlobalConst.NOT;

    public String getConfigKey() {
        return configKey;
    }

    public void setConfigKey(String configKey) {
        this.configKey = configKey;
    }

    public String getConfigName() {
        return configName;
    }

    public void setConfigName(String configName) {
        this.configName = configName;
    }

    public String getConfigType() {
        return configType;
    }

    public void setConfigType(String configType) {
        this.configType = configType;
    }

    public Integer getBuiltIn() {
        return builtIn;
    }

    public void setBuiltIn(Integer builtIn) {
        this.builtIn = builtIn;
    }

    public Integer getDeleted() {
        return deleted;
    }

    public void setDeleted(Integer deleted) {
        this.deleted = deleted;
    }

    @Override
    public String toString() {
        return "SysConfigPageQueryDTO{" +
                "configKey='" + configKey + '\'' +
                ", configName='" + configName + '\'' +
                ", configType='" + configType + '\'' +
                ", builtIn=" + builtIn +
                "} " + super.toString();
    }
}
