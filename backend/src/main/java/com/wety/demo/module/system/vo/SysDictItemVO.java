package com.wety.demo.module.system.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.wety.demo.common.entity.SysDictItemEntity;
import io.swagger.v3.oas.annotations.media.Schema;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 数据字典项返回模型。
 */
@Schema(name = "SysDictItemVO", description = "数据字典项信息")
public class SysDictItemVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 字典项唯一业务编码。 */
    @Schema(description = "字典项唯一业务编码")
    private String code;

    /** 所属字典类型编码。 */
    @Schema(description = "所属字典类型编码")
    private String dictType;

    /** 字典项展示标签。 */
    @Schema(description = "字典项展示标签")
    private String itemLabel;

    /** 字典项值。 */
    @Schema(description = "字典项值")
    private String itemValue;

    /** 排序号，升序排列。 */
    @Schema(description = "排序号")
    private Integer sortOrder;

    /** 状态：1-启用，0-停用。 */
    @Schema(description = "状态：1-启用，0-停用")
    private Integer status;

    /** 前端标签样式（success/warning/error/info/default）。 */
    @Schema(description = "前端标签样式")
    private String tagType;

    /** 备注。 */
    @Schema(description = "备注")
    private String remark;

    /** 创建时间。 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @Schema(description = "创建时间")
    private LocalDateTime createTime;

    public SysDictItemVO() {
    }

    /**
     * 基于字典项实体构造展示模型。
     *
     * @param entity 字典项实体
     */
    public SysDictItemVO(SysDictItemEntity entity) {
        this.code = entity.getCode();
        this.dictType = entity.getDictType();
        this.itemLabel = entity.getItemLabel();
        this.itemValue = entity.getItemValue();
        this.sortOrder = entity.getSortOrder();
        this.status = entity.getStatus();
        this.tagType = entity.getTagType();
        this.remark = entity.getRemark();
        this.createTime = entity.getCreateTime();
    }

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

    public LocalDateTime getCreateTime() {
        return createTime;
    }

    public void setCreateTime(LocalDateTime createTime) {
        this.createTime = createTime;
    }
}
