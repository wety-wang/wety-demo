package com.wety.demo.module.job.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 启停定时任务参数。
 */
@Schema(name = "SysJobStatusUpdateDTO", description = "启停定时任务参数")
public class SysJobStatusUpdateDTO {

    @NotBlank(message = "任务编码不能为空")
    @Size(max = 40, message = "任务编码长度不能超过40")
    private String code;

    @NotNull(message = "状态不能为空")
    @Min(value = 0, message = "状态只能为0或1")
    @Max(value = 1, message = "状态只能为0或1")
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
}
