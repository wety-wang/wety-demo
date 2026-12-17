package com.wety.demo.module.job.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.wety.demo.common.entity.SysJobEntity;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.Date;

/**
 * 定时任务配置展示 VO。
 */
@Schema(name = "SysJobVO", description = "定时任务配置信息")
public class SysJobVO {

    private String code;
    private String jobName;
    private String jobGroup;
    private String beanName;
    private String methodName;
    private String methodParams;
    private String cronExpression;
    private Integer status;
    private Integer concurrent;
    private String remark;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date updateTime;

    public SysJobVO() {
    }

    public SysJobVO(SysJobEntity entity) {
        this.code = entity.getCode();
        this.jobName = entity.getJobName();
        this.jobGroup = entity.getJobGroup();
        this.beanName = entity.getBeanName();
        this.methodName = entity.getMethodName();
        this.methodParams = entity.getMethodParams();
        this.cronExpression = entity.getCronExpression();
        this.status = entity.getStatus();
        this.concurrent = entity.getConcurrent();
        this.remark = entity.getRemark();
        this.updateTime = entity.getUpdateTime();
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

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

    public Date getUpdateTime() {
        return updateTime;
    }

    public void setUpdateTime(Date updateTime) {
        this.updateTime = updateTime;
    }
}
