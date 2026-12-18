package com.wety.demo.module.file.vo;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * S3 预签名直传/下载响应模型。
 *
 * @author wety
 */
@Schema(description = "预签名URL响应信息")
public class PresignedUrlVO {

    @Schema(description = "资源业务编码")
    private String resourceCode;

    @Schema(description = "预签名直传或下载URL")
    private String presignedUrl;

    @Schema(description = "存储驱动类型")
    private String storageType;

    @Schema(description = "对象存储Key")
    private String objectKey;

    @Schema(description = "有效期（秒）")
    private long expiresInSeconds;

    public String getResourceCode() {
        return resourceCode;
    }

    public void setResourceCode(String resourceCode) {
        this.resourceCode = resourceCode;
    }

    public String getPresignedUrl() {
        return presignedUrl;
    }

    public void setPresignedUrl(String presignedUrl) {
        this.presignedUrl = presignedUrl;
    }

    public String getStorageType() {
        return storageType;
    }

    public void setStorageType(String storageType) {
        this.storageType = storageType;
    }

    public String getObjectKey() {
        return objectKey;
    }

    public void setObjectKey(String objectKey) {
        this.objectKey = objectKey;
    }

    public long getExpiresInSeconds() {
        return expiresInSeconds;
    }

    public void setExpiresInSeconds(long expiresInSeconds) {
        this.expiresInSeconds = expiresInSeconds;
    }
}
