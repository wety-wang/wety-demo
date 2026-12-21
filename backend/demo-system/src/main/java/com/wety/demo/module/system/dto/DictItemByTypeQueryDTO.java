package com.wety.demo.module.system.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 按字典类型查询启用字典项的请求参数。
 */
@Schema(name = "DictItemByTypeQueryDTO", description = "按字典类型查询字典项参数")
public class DictItemByTypeQueryDTO {

    /** 字典类型编码。 */
    @NotBlank(message = "字典类型编码不能为空")
    @Size(max = 64, message = "字典类型编码长度不能超过64")
    @Schema(description = "字典类型编码", requiredMode = Schema.RequiredMode.REQUIRED)
    private String dictType;

    public String getDictType() {
        return dictType;
    }

    public void setDictType(String dictType) {
        this.dictType = dictType;
    }

    @Override
    public String toString() {
        return "DictItemByTypeQueryDTO{" +
                "dictType='" + dictType + '\'' +
                '}';
    }
}
