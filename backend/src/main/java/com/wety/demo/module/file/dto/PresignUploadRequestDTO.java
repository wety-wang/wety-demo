package com.wety.demo.module.file.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * S3 预签名直传请求参数。
 *
 * @author wety
 */
@Schema(description = "S3 预签名直传请求参数")
public class PresignUploadRequestDTO {

    /** 原始文件名（包含扩展名）。 */
    @NotBlank(message = "文件名不能为空")
    @Size(max = 200, message = "文件名长度不能超过200")
    @Schema(description = "原始文件名", requiredMode = Schema.RequiredMode.REQUIRED)
    private String fileName;

    /** 预期 MIME Content-Type。 */
    @Size(max = 120, message = "Content-Type长度不能超过120")
    @Schema(description = "预期 Content-Type")
    private String contentType;

    /** 预估文件大小（字节）。 */
    @Min(value = 1, message = "文件大小必须大于0")
    @Schema(description = "文件大小（字节）")
    private Long fileSize;

    /** 预签名有效期（秒，范围 60~3600，默认 600）。 */
    @Min(value = 60, message = "预签名有效期不能小于60秒")
    @Max(value = 3600, message = "预签名有效期不能超过3600秒")
    @Schema(description = "预签名有效期（秒）")
    private Integer ttlSeconds;

    public String getFileName() {
        return fileName;
    }

    public void setFileName(String fileName) {
        this.fileName = fileName;
    }

    public String getContentType() {
        return contentType;
    }

    public void setContentType(String contentType) {
        this.contentType = contentType;
    }

    public Long getFileSize() {
        return fileSize;
    }

    public void setFileSize(Long fileSize) {
        this.fileSize = fileSize;
    }

    public Integer getTtlSeconds() {
        return ttlSeconds;
    }

    public void setTtlSeconds(Integer ttlSeconds) {
        this.ttlSeconds = ttlSeconds;
    }
}
