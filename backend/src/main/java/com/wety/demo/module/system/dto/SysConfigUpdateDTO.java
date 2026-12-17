package com.wety.demo.module.system.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 修改系统参数配置参数。
 */
@Schema(name = "SysConfigUpdateDTO", description = "修改系统参数配置参数")
public class SysConfigUpdateDTO {

    /** 系统参数唯一业务编码。 */
    @NotBlank(message = "参数业务编码不能为空")
    @Size(max = 40, message = "参数业务编码长度不能超过40")
    @Schema(description = "参数业务编码", requiredMode = Schema.RequiredMode.REQUIRED)
    private String code;

    /** 参数键名。 */
    @NotBlank(message = "参数键名不能为空")
    @Size(max = 100, message = "参数键名长度不能超过100")
    @Schema(description = "参数键名", requiredMode = Schema.RequiredMode.REQUIRED)
    private String configKey;

    /** 参数名称。 */
    @NotBlank(message = "参数名称不能为空")
    @Size(max = 100, message = "参数名称长度不能超过100")
    @Schema(description = "参数名称", requiredMode = Schema.RequiredMode.REQUIRED)
    private String configName;

    /** 参数键值。 */
    @NotNull(message = "参数键值不能为空")
    @Size(max = 2000, message = "参数键值长度不能超过2000")
    @Schema(description = "参数键值", requiredMode = Schema.RequiredMode.REQUIRED)
    private String configValue;

    /** 参数类型：STRING/NUMBER/BOOLEAN/JSON。 */
    @Size(max = 32, message = "参数类型长度不能超过32")
    @Schema(description = "参数类型：STRING/NUMBER/BOOLEAN/JSON")
    private String configType;

    /** 是否系统内置：1-是，0-否。 */
    @Min(value = 0, message = "内置标识只能为0或1")
    @Max(value = 1, message = "内置标识只能为0或1")
    @Schema(description = "是否系统内置：1-是，0-否")
    private Integer builtIn;

    /** 备注。 */
    @Size(max = 500, message = "备注长度不能超过500")
    @Schema(description = "备注")
    private String remark;

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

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

    public String getConfigValue() {
        return configValue;
    }

    public void setConfigValue(String configValue) {
        this.configValue = configValue;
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

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
    }

    @Override
    public String toString() {
        return "SysConfigUpdateDTO{" +
                "code='" + code + '\'' +
                ", configKey='" + configKey + '\'' +
                ", configName='" + configName + '\'' +
                ", configType='" + configType + '\'' +
                ", builtIn=" + builtIn +
                '}';
    }
}
