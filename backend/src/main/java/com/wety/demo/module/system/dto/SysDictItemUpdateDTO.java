package com.wety.demo.module.system.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 修改数据字典项参数。
 */
@Schema(name = "SysDictItemUpdateDTO", description = "修改数据字典项参数")
public class SysDictItemUpdateDTO {

    /** 字典项唯一业务编码。 */
    @NotBlank(message = "字典项业务编码不能为空")
    @Size(max = 40, message = "字典项业务编码长度不能超过40")
    @Schema(description = "字典项业务编码", requiredMode = Schema.RequiredMode.REQUIRED)
    private String code;

    /** 所属字典类型编码（可选，传入时校验类型存在性）。 */
    @Size(max = 64, message = "字典类型编码长度不能超过64")
    @Schema(description = "所属字典类型编码")
    private String dictType;

    /** 字典项展示标签。 */
    @NotBlank(message = "字典项标签不能为空")
    @Size(max = 100, message = "字典项标签长度不能超过100")
    @Schema(description = "字典项展示标签", requiredMode = Schema.RequiredMode.REQUIRED)
    private String itemLabel;

    /** 字典项值。 */
    @NotBlank(message = "字典项值不能为空")
    @Size(max = 100, message = "字典项值长度不能超过100")
    @Schema(description = "字典项值", requiredMode = Schema.RequiredMode.REQUIRED)
    private String itemValue;

    /** 排序号。 */
    @Schema(description = "排序号")
    private Integer sortOrder;

    /** 状态：1-启用，0-停用。 */
    @Min(value = 0, message = "状态值只能为0或1")
    @Max(value = 1, message = "状态值只能为0或1")
    @Schema(description = "状态：1-启用，0-停用")
    private Integer status;

    /** 前端标签样式（如 success/warning/error/info/default）。 */
    @Size(max = 32, message = "标签样式长度不能超过32")
    @Schema(description = "前端标签样式")
    private String tagType;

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

    public String getItemLabel() {
        return itemLabel;
    }

    public void setItemLabel(String itemLabel) {
        this.itemLabel = itemLabel;
    }

    public String getItemValue() {
        return itemValue;
    }

    public void setItemValue(String itemValue) {
        this.itemValue = itemValue;
    }

    public Integer getSortOrder() {
        return sortOrder;
    }

    public void setSortOrder(Integer sortOrder) {
        this.sortOrder = sortOrder;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public String getTagType() {
        return tagType;
    }

    public void setTagType(String tagType) {
        this.tagType = tagType;
    }

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
    }

    @Override
    public String toString() {
        return "SysDictItemUpdateDTO{" +
                "code='" + code + '\'' +
                ", dictType='" + dictType + '\'' +
                ", itemLabel='" + itemLabel + '\'' +
                ", itemValue='" + itemValue + '\'' +
                ", sortOrder=" + sortOrder +
                ", status=" + status +
                '}';
    }
}
