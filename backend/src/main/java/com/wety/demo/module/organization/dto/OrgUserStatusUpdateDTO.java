package com.wety.demo.module.organization.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 启停用户参数。
 */
@Schema(name = "OrgUserStatusUpdateDTO", description = "启停用户参数")
public class OrgUserStatusUpdateDTO {

    /** 账号业务编码。 */
    @NotBlank(message = "用户编码不能为空")
    @Size(max = 40, message = "用户编码长度不能超过40")
    @Schema(description = "账号业务编码", requiredMode = Schema.RequiredMode.REQUIRED)
    private String code;

    /** 目标状态：0-启用，1-禁用。 */
    @NotNull(message = "账号状态不能为空")
    @Schema(description = "目标状态：0-启用，1-禁用", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer disabled;

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public Integer getDisabled() {
        return disabled;
    }

    public void setDisabled(Integer disabled) {
        this.disabled = disabled;
    }

    @Override
    public String toString() {
        return "OrgUserStatusUpdateDTO{" +
                "code='" + code + '\'' +
                ", disabled=" + disabled +
                '}';
    }
}
