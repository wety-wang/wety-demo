package com.wety.demo.module.job.vo;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 白名单定时任务处理器可选项 VO。
 */
@Schema(name = "JobHandlerOptionVO", description = "白名单定时任务处理器")
public class JobHandlerOptionVO {

    @Schema(description = "Bean名称")
    private String beanName;

    @Schema(description = "方法名")
    private String methodName;

    @Schema(description = "处理器描述")
    private String description;

    public JobHandlerOptionVO() {
    }

    public JobHandlerOptionVO(String beanName, String methodName, String description) {
        this.beanName = beanName;
        this.methodName = methodName;
        this.description = description;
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

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }
}
