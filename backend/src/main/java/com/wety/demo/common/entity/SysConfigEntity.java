package com.wety.demo.common.entity;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.SQLRestriction;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 系统参数配置实体。
 */
@Entity
@Table(name = "sys_config")
@SQLRestriction("deleted = 0")
@Schema(description = "系统参数配置表")
public class SysConfigEntity implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 数据库主键。 */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Schema(description = "数据库主键")
    private Long id;

    /** 系统参数唯一业务编码。 */
    @Column(name = "code", nullable = false, length = 40)
    @Schema(description = "系统参数唯一业务编码")
    private String code;

    /** 参数键名。 */
    @Column(name = "config_key", nullable = false, length = 100)
    @Schema(description = "参数键名")
    private String configKey;

    /** 参数名称。 */
    @Column(name = "config_name", nullable = false, length = 100)
    @Schema(description = "参数名称")
    private String configName;

    /** 参数键值。 */
    @Column(name = "config_value", nullable = false, length = 2000)
    @Schema(description = "参数键值")
    private String configValue;

    /** 参数类型：STRING/NUMBER/BOOLEAN/JSON。 */
    @Column(name = "config_type", nullable = false, length = 32)
    @Schema(description = "参数类型：STRING/NUMBER/BOOLEAN/JSON")
    private String configType;

    /** 是否系统内置：1-是（禁止删除），0-否。 */
    @Column(name = "built_in", nullable = false, columnDefinition = "TINYINT")
    @Schema(description = "是否系统内置：1-是，0-否")
    private Integer builtIn;

    /** 备注。 */
    @Column(name = "remark", length = 500)
    @Schema(description = "备注")
    private String remark;

    /** 创建人业务编码。 */
    @Column(name = "create_user", length = 40)
    @Schema(description = "创建人业务编码")
    private String createUser;

    /** 更新人业务编码。 */
    @Column(name = "update_user", length = 40)
    @Schema(description = "更新人业务编码")
    private String updateUser;

    /** 创建时间。 */
    @Column(name = "create_time")
    @Schema(description = "创建时间")
    private LocalDateTime createTime;

    /** 更新时间。 */
    @Column(name = "update_time")
    @Schema(description = "更新时间")
    private LocalDateTime updateTime;

    /** 是否删除：0-否，1-是。 */
    @Column(name = "deleted", nullable = false, columnDefinition = "TINYINT")
    @Schema(description = "是否删除：0-否，1-是")
    private Integer deleted;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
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

    public String getCreateUser() {
        return createUser;
    }

    public void setCreateUser(String createUser) {
        this.createUser = createUser;
    }

    public String getUpdateUser() {
        return updateUser;
    }

    public void setUpdateUser(String updateUser) {
        this.updateUser = updateUser;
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

    public Integer getDeleted() {
        return deleted;
    }

    public void setDeleted(Integer deleted) {
        this.deleted = deleted;
    }

    @Override
    public String toString() {
        return "SysConfigEntity{" +
                "id=" + id +
                ", code='" + code + '\'' +
                ", configKey='" + configKey + '\'' +
                ", configName='" + configName + '\'' +
                ", configType='" + configType + '\'' +
                ", builtIn=" + builtIn +
                ", deleted=" + deleted +
                '}';
    }
}
