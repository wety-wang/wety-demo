package com.wety.demo.module.job.dto;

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
 * 定时任务分页查询参数。
 */
@Schema(name = "SysJobPageQueryDTO", description = "定时任务分页查询参数")
public class SysJobPageQueryDTO extends PageableDTO implements CriteriaQueryObject {

    @Size(max = 100, message = "任务名称长度不能超过100")
    @CriteriaExpression(expressionType = ExpressionType.LIKE)
    private String jobName;

    @Size(max = 64, message = "任务分组长度不能超过64")
    @CriteriaExpression(expressionType = ExpressionType.EQUAL)
    private String jobGroup;

    @Min(value = 0, message = "状态只能为0或1")
    @Max(value = 1, message = "状态只能为0或1")
    @CriteriaExpression(expressionType = ExpressionType.EQUAL)
    private Integer status;

    @CriteriaExpression(expressionType = ExpressionType.EQUAL)
    @Schema(hidden = true)
    private Integer deleted = GlobalConst.NOT;

    public String getJobName() {
        return jobName;
    }

    public void setJobName(String jobName) {
        this.jobName = jobName;
    }

    public String getJobGroup() {
        return jobGroup;
    }

    public void setJobGroup(String jobGroup) {
        this.jobGroup = jobGroup;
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
}
