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
 * 数据字典项分页查询参数。
 */
@Schema(name = "SysDictItemPageQueryDTO", description = "数据字典项分页查询参数")
public class SysDictItemPageQueryDTO extends PageableDTO implements CriteriaQueryObject {

    /** 所属字典类型编码精确匹配。 */
    @Size(max = 64, message = "字典类型编码长度不能超过64")
    @CriteriaExpression(expressionType = ExpressionType.EQUAL)
    @Schema(description = "所属字典类型编码")
    private String dictType;

    /** 字典项标签模糊搜索。 */
    @Size(max = 100, message = "字典项标签长度不能超过100")
    @CriteriaExpression(expressionType = ExpressionType.LIKE)
    @Schema(description = "字典项标签模糊搜索")
    private String itemLabel;

    /** 字典项值模糊搜索。 */
    @Size(max = 100, message = "字典项值长度不能超过100")
    @CriteriaExpression(expressionType = ExpressionType.LIKE)
    @Schema(description = "字典项值模糊搜索")
    private String itemValue;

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
        return "SysDictItemPageQueryDTO{" +
                "dictType='" + dictType + '\'' +
                ", itemLabel='" + itemLabel + '\'' +
                ", itemValue='" + itemValue + '\'' +
                ", status=" + status +
                "} " + super.toString();
    }
}
