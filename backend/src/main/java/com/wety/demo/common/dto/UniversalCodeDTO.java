package com.wety.demo.common.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

/**
 * 通用业务编码请求参数。
 *
 * @author wety
 */
@Schema(description = "通用Code")
public class UniversalCodeDTO {

    /** 业务唯一编码。 */
    @NotBlank(message = "编号不能为空")
    @Schema(description = "编号")
    private String code;

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    @Override
    public String toString() {
        return "UniversalCodeDTO{" + "code='" + code + '\'' + '}';
    }
}
