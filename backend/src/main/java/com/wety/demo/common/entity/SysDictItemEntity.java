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
 * 数据字典项实体。
 */
@Entity
@Table(name = "sys_dict_item")
@SQLRestriction("deleted = 0")
@Schema(description = "数据字典项表")
public class SysDictItemEntity implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 数据库主键。 */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Schema(description = "数据库主键")
    private Long id;

    /** 字典项唯一业务编码。 */
    @Column(name = "code", nullable = false, length = 40)
    @Schema(description = "字典项唯一业务编码")
    private String code;

    /** 所属字典类型编码。 */
    @Column(name = "dict_type", nullable = false, length = 64)
    @Schema(description = "所属字典类型编码")
    private String dictType;

    /** 字典项展示标签。 */
    @Column(name = "item_label", nullable = false, length = 100)
    @Schema(description = "字典项展示标签")
    private String itemLabel;

    /** 字典项值。 */
    @Column(name = "item_value", nullable = false, length = 100)
    @Schema(description = "字典项值")
    private String itemValue;

    /** 排序号，升序排列。 */
    @Column(name = "sort_order", nullable = false)
    @Schema(description = "排序号，升序排列")
    private Integer sortOrder;

    /** 状态：1-启用，0-停用。 */
    @Column(name = "status", nullable = false, columnDefinition = "TINYINT")
    @Schema(description = "状态：1-启用，0-停用")
    private Integer status;

    /** 前端标签样式（success/warning/error/info/default）。 */
    @Column(name = "tag_type", length = 32)
    @Schema(description = "前端标签样式")
    private String tagType;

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
        return "SysDictItemEntity{" +
                "id=" + id +
                ", code='" + code + '\'' +
                ", dictType='" + dictType + '\'' +
                ", itemLabel='" + itemLabel + '\'' +
                ", itemValue='" + itemValue + '\'' +
                ", sortOrder=" + sortOrder +
                ", status=" + status +
                ", deleted=" + deleted +
                '}';
    }
}
