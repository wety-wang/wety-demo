package com.wety.demo.module.system.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 按参数键名查询系统参数的请求参数。
 */
@Schema(name = "SysConfigKeyQueryDTO", description = "按参数键名查询系统参数")
public class SysConfigKeyQueryDTO {

    /** 参数键名。 */
    @NotBlank(message = "参数键名不能为空")
    @Size(max = 100, message = "参数键名长度不能超过100")
    @Schema(description = "参数键名", requiredMode = Schema.RequiredMode.REQUIRED)
    private String configKey;

    public String getConfigKey() {
        return configKey;
    }

    public void setConfigKey(String configKey) {
        this.configKey = configKey;
    }

    @Override
    public String toString() {
        return "SysConfigKeyQueryDTO{" +
                "configKey='" + configKey + '\'' +
                '}';
    }
}
