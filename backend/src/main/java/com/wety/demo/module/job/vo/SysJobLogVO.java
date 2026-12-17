package com.wety.demo.module.job.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.wety.demo.common.entity.SysJobLogEntity;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.Date;

/**
 * 定时任务执行日志展示 VO。
 */
@Schema(name = "SysJobLogVO", description = "定时任务执行日志")
public class SysJobLogVO {

    private String code;
    private String jobCode;
    private String jobName;
    private String beanName;
    private String methodName;
    private String methodParams;
    private Integer status;
    private Long durationMs;
    private String errorMessage;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date startTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date endTime;

    public SysJobLogVO() {
    }

    public SysJobLogVO(SysJobLogEntity entity) {
        this.code = entity.getCode();
        this.jobCode = entity.getJobCode();
        this.jobName = entity.getJobName();
        this.beanName = entity.getBeanName();
        this.methodName = entity.getMethodName();
        this.methodParams = entity.getMethodParams();
        this.status = entity.getStatus();
        this.durationMs = entity.getDurationMs();
        this.errorMessage = entity.getErrorMessage();
        this.startTime = entity.getStartTime();
        this.endTime = entity.getEndTime();
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getJobCode() {
        return jobCode;
    }

    public void setJobCode(String jobCode) {
        this.jobCode = jobCode;
    }

    public String getJobName() {
        return jobName;
    }

    public void setJobName(String jobName) {
        this.jobName = jobName;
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

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public Long getDurationMs() {
        return durationMs;
    }

    public void setDurationMs(Long durationMs) {
        this.durationMs = durationMs;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }

    public Date getStartTime() {
        return startTime;
    }

    public void setStartTime(Date startTime) {
        this.startTime = startTime;
    }

    public Date getEndTime() {
        return endTime;
    }

    public void setEndTime(Date endTime) {
        this.endTime = endTime;
    }
}
