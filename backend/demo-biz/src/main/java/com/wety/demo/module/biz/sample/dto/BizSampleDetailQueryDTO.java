package com.wety.demo.module.biz.sample.dto;

import com.wety.demo.core.validation.NoHtml;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 业务示例详情查询入参（演示 GET 请求通过 {@code @ModelAttribute} 绑定参数，不使用 {@code @PathVariable}）。
 */
@Schema(description = "业务示例详情查询入参")
public class BizSampleDetailQueryDTO {

    /** 示例业务编码。 */
    @Schema(description = "示例业务编码", example = "sample-001")
    @NotBlank(message = "业务编码不能为空")
    @Size(max = 40, message = "业务编码长度不能超过40")
    @NoHtml
    private String code;

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }
}
