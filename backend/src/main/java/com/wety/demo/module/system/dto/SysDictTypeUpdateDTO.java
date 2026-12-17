package com.wety.demo.module.system.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 修改数据字典类型参数。
 */
@Schema(name = "SysDictTypeUpdateDTO", description = "修改数据字典类型参数")
public class SysDictTypeUpdateDTO {

    /** 字典类型唯一业务编码。 */
    @NotBlank(message = "字典类型业务编码不能为空")
    @Size(max = 40, message = "字典类型业务编码长度不能超过40")
    @Schema(description = "字典类型业务编码", requiredMode = Schema.RequiredMode.REQUIRED)
    private String code;

    /** 字典类型编码（若修改将同步级联更新子字典项）。 */
    @NotBlank(message = "字典类型编码不能为空")
    @Size(max = 64, message = "字典类型编码长度不能超过64")
    @Schema(description = "字典类型编码", requiredMode = Schema.RequiredMode.REQUIRED)
    private String dictType;

    /** 字典类型名称。 */
    @NotBlank(message = "字典类型名称不能为空")
    @Size(max = 100, message = "字典类型名称长度不能超过100")
    @Schema(description = "字典类型名称", requiredMode = Schema.RequiredMode.REQUIRED)
    private String dictName;

    /** 状态：1-启用，0-停用。 */
    @Min(value = 0, message = "状态值只能为0或1")
    @Max(value = 1, message = "状态值只能为0或1")
    @Schema(description = "状态：1-启用，0-停用")
    private Integer status;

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

    public String getDictType() {
        return dictType;
    }

    public void setDictType(String dictType) {
        this.dictType = dictType;
    }

    public String getDictName() {
        return dictName;
    }

    public void setDictName(String dictName) {
        this.dictName = dictName;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
    }

    @Override
    public String toString() {
        return "SysDictTypeUpdateDTO{" +
                "code='" + code + '\'' +
                ", dictType='" + dictType + '\'' +
                ", dictName='" + dictName + '\'' +
                ", status=" + status +
                '}';
    }
}
