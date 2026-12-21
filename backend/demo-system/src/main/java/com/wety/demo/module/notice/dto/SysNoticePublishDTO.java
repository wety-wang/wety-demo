package com.wety.demo.module.notice.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 发布或撤回通知参数。
 */
@Schema(name = "SysNoticePublishDTO", description = "发布或撤回通知参数")
public class SysNoticePublishDTO {

    /** 通知业务编码。 */
    @NotBlank(message = "通知编码不能为空")
    @Size(max = 40, message = "通知编码长度不能超过40")
    @Schema(description = "通知业务编码")
    private String code;

    /** 目标状态：1-发布，2-撤回。 */
    @NotNull(message = "目标状态不能为空")
    @Min(value = 1, message = "发布状态只能为1或2")
    @Max(value = 2, message = "发布状态只能为1或2")
    @Schema(description = "目标状态：1-发布，2-撤回")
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
