package com.wety.demo.module.job.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 新增定时任务参数。
 */
@Schema(name = "SysJobAddDTO", description = "新增定时任务参数")
public class SysJobAddDTO {

    @NotBlank(message = "任务名称不能为空")
    @Size(max = 100, message = "任务名称长度不能超过100")
    private String jobName;

    @Size(max = 64, message = "任务分组长度不能超过64")
    private String jobGroup;

    @NotBlank(message = "Bean名称不能为空")
    @Size(max = 100, message = "Bean名称长度不能超过100")
    private String beanName;

    @NotBlank(message = "方法名不能为空")
    @Size(max = 100, message = "方法名长度不能超过100")
    private String methodName;

    @Size(max = 500, message = "方法参数长度不能超过500")
    private String methodParams;

    @NotBlank(message = "Cron表达式不能为空")
    @Size(max = 64, message = "Cron表达式长度不能超过64")
    private String cronExpression;

    @Min(value = 0, message = "状态只能为0或1")
    @Max(value = 1, message = "状态只能为0或1")
    private Integer status;

    @Min(value = 0, message = "并发标志只能为0或1")
    @Max(value = 1, message = "并发标志只能为0或1")
    private Integer concurrent;

    @Size(max = 500, message = "备注长度不能超过500")
    private String remark;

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

    public String getBeanName() {
        return beanName;
    }

    public void setBeanName(String beanName) {
        this.beanName = beanName;
    }

    public String getMethodName() {
        return methodName;
    }

    public void setMethodName(String methodName) {
        this.methodName = methodName;
    }

    public String getMethodParams() {
        return methodParams;
    }

    public void setMethodParams(String methodParams) {
        this.methodParams = methodParams;
    }

    public String getCronExpression() {
        return cronExpression;
    }

    public void setCronExpression(String cronExpression) {
        this.cronExpression = cronExpression;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public Integer getConcurrent() {
        return concurrent;
    }

    public void setConcurrent(Integer concurrent) {
        this.concurrent = concurrent;
    }

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
    }
}
