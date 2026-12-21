package com.wety.demo.module.biz.sample.vo;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 业务示例写操作结果返回模型（遵循规范使用具名 VO，不使用 Map）。
 */
@Schema(description = "业务示例操作结果")
public class BizSampleOperationVO {

    /** 业务唯一编码。 */
    @Schema(description = "业务唯一编码")
    private String code;

    /** 操作提示信息。 */
    @Schema(description = "操作提示信息")
    private String message;

    public BizSampleOperationVO() {
    }

    public BizSampleOperationVO(String code, String message) {
        this.code = code;
        this.message = message;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }
}
