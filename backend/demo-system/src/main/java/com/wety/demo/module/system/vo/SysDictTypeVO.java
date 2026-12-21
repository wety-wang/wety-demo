package com.wety.demo.module.system.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.wety.demo.common.entity.SysDictTypeEntity;
import io.swagger.v3.oas.annotations.media.Schema;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 数据字典类型返回模型。
 */
@Schema(name = "SysDictTypeVO", description = "数据字典类型信息")
public class SysDictTypeVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 字典类型唯一业务编码。 */
    @Schema(description = "字典类型唯一业务编码")
    private String code;

    /** 字典类型编码。 */
    @Schema(description = "字典类型编码")
    private String dictType;

    /** 字典类型名称。 */
    @Schema(description = "字典类型名称")
    private String dictName;

    /** 状态：1-启用，0-停用。 */
    @Schema(description = "状态：1-启用，0-停用")
    private Integer status;

    /** 备注。 */
    @Schema(description = "备注")
    private String remark;

    /** 创建时间。 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @Schema(description = "创建时间")
    private LocalDateTime createTime;

    /** 更新时间。 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @Schema(description = "更新时间")
    private LocalDateTime updateTime;

    public SysDictTypeVO() {
    }

    /**
     * 基于字典类型实体构造展示模型。
     *
     * @param entity 字典类型实体
     */
    public SysDictTypeVO(SysDictTypeEntity entity) {
        this.code = entity.getCode();
        this.dictType = entity.getDictType();
        this.dictName = entity.getDictName();
        this.status = entity.getStatus();
        this.remark = entity.getRemark();
        this.createTime = entity.getCreateTime();
        this.updateTime = entity.getUpdateTime();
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

    public LocalDateTime getCreateTime() {
        return createTime;
    }

    public void setCreateTime(LocalDateTime createTime) {
        this.createTime = createTime;
    }

    public LocalDateTime getUpdateTime() {
        return updateTime;
    }

    public void setUpdateTime(LocalDateTime updateTime) {
        this.updateTime = updateTime;
    }
}
