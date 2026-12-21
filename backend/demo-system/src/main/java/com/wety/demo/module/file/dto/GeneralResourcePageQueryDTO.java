package com.wety.demo.module.file.dto;

import com.wety.demo.common.constant.GlobalConst;
import com.wety.demo.common.dto.PageableDTO;
import com.wety.demo.common.jpa.CriteriaExpression;
import com.wety.demo.common.jpa.CriteriaQueryObject;
import com.wety.demo.common.jpa.ExpressionType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;

/**
 * 文件资源分页查询参数。
 */
@Schema(name = "GeneralResourcePageQueryDTO", description = "文件资源分页查询参数")
public class GeneralResourcePageQueryDTO extends PageableDTO implements CriteriaQueryObject {

    /** 原始文件名模糊搜索。 */
    @Size(max = 200, message = "文件名长度不能超过200")
    @CriteriaExpression(expressionType = ExpressionType.LIKE)
    @Schema(description = "原始文件名模糊搜索")
    private String original;

    /** 存储类型筛选：LOCAL/S3。 */
    @Size(max = 20, message = "存储类型长度不能超过20")
    @CriteriaExpression(expressionType = ExpressionType.EQUAL)
    @Schema(description = "存储类型：LOCAL/S3")
    private String storageType;

    /** 文件扩展名筛选。 */
    @Size(max = 32, message = "扩展名长度不能超过32")
    @CriteriaExpression(expressionType = ExpressionType.EQUAL)
    @Schema(description = "文件扩展名")
    private String extension;

    /** 软删除过滤条件（服务层强制设为 0）。 */
    @CriteriaExpression(expressionType = ExpressionType.EQUAL)
    @Schema(hidden = true)
    private Integer deleted = GlobalConst.NOT;

    public String getOriginal() {
        return original;
    }

    public void setOriginal(String original) {
        this.original = original;
    }

    public String getStorageType() {
        return storageType;
    }

    public void setStorageType(String storageType) {
        this.storageType = storageType;
    }

    public String getExtension() {
        return extension;
    }

    public void setExtension(String extension) {
        this.extension = extension;
    }

    public Integer getDeleted() {
        return deleted;
    }

    public void setDeleted(Integer deleted) {
        this.deleted = deleted;
    }
}
