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
 * 数据字典类型实体。
 */
@Entity
@Table(name = "sys_dict_type")
@SQLRestriction("deleted = 0")
@Schema(description = "数据字典类型表")
public class SysDictTypeEntity implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 数据库主键。 */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Schema(description = "数据库主键")
    private Long id;

    /** 字典类型唯一业务编码。 */
    @Column(name = "code", nullable = false, length = 40)
    @Schema(description = "字典类型唯一业务编码")
    private String code;

    /** 字典类型编码。 */
    @Column(name = "dict_type", nullable = false, length = 64)
    @Schema(description = "字典类型编码")
    private String dictType;

    /** 字典类型名称。 */
    @Column(name = "dict_name", nullable = false, length = 100)
    @Schema(description = "字典类型名称")
    private String dictName;

    /** 状态：1-启用，0-停用。 */
    @Column(name = "status", nullable = false, columnDefinition = "TINYINT")
    @Schema(description = "状态：1-启用，0-停用")
    private Integer status;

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
        return "SysDictTypeEntity{" +
                "id=" + id +
                ", code='" + code + '\'' +
                ", dictType='" + dictType + '\'' +
                ", dictName='" + dictName + '\'' +
                ", status=" + status +
                ", deleted=" + deleted +
                '}';
    }
}
