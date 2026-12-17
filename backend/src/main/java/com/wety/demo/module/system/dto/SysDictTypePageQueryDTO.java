package com.wety.demo.module.system.dto;

import com.wety.demo.common.constant.GlobalConst;
import com.wety.demo.common.dto.PageableDTO;
import com.wety.demo.common.jpa.CriteriaExpression;
import com.wety.demo.common.jpa.CriteriaQueryObject;
import com.wety.demo.common.jpa.ExpressionType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

/**
 * 数据字典类型分页查询参数。
 */
@Schema(name = "SysDictTypePageQueryDTO", description = "数据字典类型分页查询参数")
public class SysDictTypePageQueryDTO extends PageableDTO implements CriteriaQueryObject {

    /** 字典类型编码模糊搜索。 */
    @Size(max = 64, message = "字典类型编码长度不能超过64")
    @CriteriaExpression(expressionType = ExpressionType.LIKE)
    @Schema(description = "字典类型编码模糊搜索")
    private String dictType;

    /** 字典类型名称模糊搜索。 */
    @Size(max = 100, message = "字典类型名称长度不能超过100")
    @CriteriaExpression(expressionType = ExpressionType.LIKE)
    @Schema(description = "字典类型名称模糊搜索")
    private String dictName;

    /** 状态筛选：1-启用，0-停用。 */
    @Min(value = 0, message = "状态值只能为0或1")
    @Max(value = 1, message = "状态值只能为0或1")
    @CriteriaExpression(expressionType = ExpressionType.EQUAL)
    @Schema(description = "状态：1-启用，0-停用")
    private Integer status;

    /** 软删除过滤条件（服务层强制设为未删除）。 */
    @CriteriaExpression(expressionType = ExpressionType.EQUAL)
    @Schema(hidden = true)
    private Integer deleted = GlobalConst.NOT;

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

    public Integer getDeleted() {
        return deleted;
    }

    public void setDeleted(Integer deleted) {
        this.deleted = deleted;
    }

    @Override
    public String toString() {
        return "SysDictTypePageQueryDTO{" +
                "dictType='" + dictType + '\'' +
                ", dictName='" + dictName + '\'' +
                ", status=" + status +
                "} " + super.toString();
    }
}
