package com.wety.demo.common.entity;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 业务表通用审计与软删除基类（供新业务实体继承复用）。
 *
 * <p>统一规范 {@code code}（VARCHAR 40）、审计字段（{@code createUser} / {@code updateUser} /
 * {@code createTime} / {@code updateTime}）与逻辑删除标记 {@code deleted}。</p>
 *
 * @author wety
 */
@MappedSuperclass
public abstract class BaseAuditEntity implements Serializable {

    private static final long serialVersionUID = 1L;

    @Column(name = "code", nullable = false, length = 40)
    @Schema(description = "业务唯一标识")
    private String code;

    @Column(name = "create_user", length = 40)
    @Schema(description = "创建人业务编码")
    private String createUser;

    @Column(name = "update_user", length = 40)
    @Schema(description = "更新人业务编码")
    private String updateUser;

    @Column(name = "create_time", nullable = false)
    @Schema(description = "创建时间")
    private LocalDateTime createTime;

    @Column(name = "update_time", nullable = false)
    @Schema(description = "更新时间")
    private LocalDateTime updateTime;

    @Column(name = "deleted", nullable = false, columnDefinition = "TINYINT(1)")
    @Schema(description = "是否删除：0-否，1-是")
    private Integer deleted = 0;

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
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
}
