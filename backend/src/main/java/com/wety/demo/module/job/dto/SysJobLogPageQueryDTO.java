package com.wety.demo.module.job.dto;

import com.wety.demo.common.dto.PageableDTO;
import com.wety.demo.common.jpa.CriteriaExpression;
import com.wety.demo.common.jpa.CriteriaQueryObject;
import com.wety.demo.common.jpa.ExpressionType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

/**
 * 定时任务执行日志分页查询参数。
 */
@Schema(name = "SysJobLogPageQueryDTO", description = "定时任务执行日志分页查询参数")
public class SysJobLogPageQueryDTO extends PageableDTO implements CriteriaQueryObject {

    @Size(max = 40, message = "任务编码长度不能超过40")
    @CriteriaExpression(expressionType = ExpressionType.EQUAL)
    private String jobCode;

    @Min(value = 0, message = "执行状态只能为0或1")
    @Max(value = 1, message = "执行状态只能为0或1")
    @CriteriaExpression(expressionType = ExpressionType.EQUAL)
    private Integer status;

    public String getJobCode() {
        return jobCode;
    }

    public void setJobCode(String jobCode) {
        this.jobCode = jobCode;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }
}
