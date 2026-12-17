package com.wety.demo.module.organization.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 启停岗位参数。
 */
@Schema(name = "PositionStatusUpdateDTO", description = "启停岗位参数")
public class PositionStatusUpdateDTO {

    /** 岗位业务编码。 */
    @NotBlank(message = "岗位业务编码不能为空")
    @Size(max = 40, message = "岗位业务编码长度不能超过40")
    @Schema(description = "岗位业务编码", requiredMode = Schema.RequiredMode.REQUIRED)
    private String code;

    /** 目标状态：1-启用，0-停用。 */
    @NotNull(message = "状态不能为空")
    @Schema(description = "目标状态：1-启用，0-停用", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer status;

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    @Override
    public String toString() {
        return "PositionStatusUpdateDTO{" +
                "code='" + code + '\'' +
                ", status=" + status +
                '}';
    }
}
