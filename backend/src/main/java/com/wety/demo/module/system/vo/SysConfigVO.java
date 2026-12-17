package com.wety.demo.module.system.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.wety.demo.common.entity.SysConfigEntity;
import io.swagger.v3.oas.annotations.media.Schema;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 系统参数配置返回模型。
 */
@Schema(name = "SysConfigVO", description = "系统参数配置信息")
public class SysConfigVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 系统参数唯一业务编码。 */
    @Schema(description = "系统参数唯一业务编码")
    private String code;

    /** 参数键名。 */
    @Schema(description = "参数键名")
    private String configKey;

    /** 参数名称。 */
    @Schema(description = "参数名称")
    private String configName;

    /** 参数键值。 */
    @Schema(description = "参数键值")
    private String configValue;

    /** 参数类型：STRING/NUMBER/BOOLEAN/JSON。 */
    @Schema(description = "参数类型：STRING/NUMBER/BOOLEAN/JSON")
    private String configType;

    /** 是否系统内置：1-是，0-否。 */
    @Schema(description = "是否系统内置：1-是，0-否")
    private Integer builtIn;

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

    public SysConfigVO() {
    }

    /**
     * 基于系统参数实体构造展示模型。
     *
     * @param entity 系统参数实体
     */
    public SysConfigVO(SysConfigEntity entity) {
        this.code = entity.getCode();
        this.configKey = entity.getConfigKey();
        this.configName = entity.getConfigName();
        this.configValue = entity.getConfigValue();
        this.configType = entity.getConfigType();
        this.builtIn = entity.getBuiltIn();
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

    public String getConfigKey() {
        return configKey;
    }

    public void setConfigKey(String configKey) {
        this.configKey = configKey;
    }

    public String getConfigName() {
        return configName;
    }

    public void setConfigName(String configName) {
        this.configName = configName;
    }

    public String getConfigValue() {
        return configValue;
    }

    public void setConfigValue(String configValue) {
        this.configValue = configValue;
    }

    public String getConfigType() {
        return configType;
    }

    public void setConfigType(String configType) {
        this.configType = configType;
    }

    public Integer getBuiltIn() {
        return builtIn;
    }

    public void setBuiltIn(Integer builtIn) {
        this.builtIn = builtIn;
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
