package com.wety.demo.module.file.storage;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * S3 兼容对象存储配置属性（支持 AWS S3、MinIO、阿里云 OSS、腾讯云 COS 等）。
 *
 * @author wety
 */
@Component
@ConfigurationProperties(prefix = "application.upload.s3")
public class S3Properties {

    /** S3 服务端点 URL（如 http://127.0.0.1:9000）。 */
    private String endpoint;

    /** 区域标识，默认 us-east-1。 */
    private String region = "us-east-1";

    /** 目标存储桶名称。 */
    private String bucket = "wety-demo";

    /** 访问密钥 AccessKey。 */
    private String accessKey;

    /** 访问密钥 SecretKey。 */
    private String secretKey;

    /** 是否启用 Path-Style 访问（MinIO 通常需要 true）。 */
    private boolean pathStyleAccess = true;

    /** 可选对外访问基础域名。 */
    private String publicBaseUrl;

    public String getEndpoint() {
        return endpoint;
    }

    public void setEndpoint(String endpoint) {
        this.endpoint = endpoint;
    }

    public String getRegion() {
        return region;
    }

    public void setRegion(String region) {
        this.region = region;
    }

    public String getBucket() {
        return bucket;
    }

    public void setBucket(String bucket) {
        this.bucket = bucket;
    }

    public String getAccessKey() {
        return accessKey;
    }

    public void setAccessKey(String accessKey) {
        this.accessKey = accessKey;
    }

    public String getSecretKey() {
        return secretKey;
    }

    public void setSecretKey(String secretKey) {
        this.secretKey = secretKey;
    }

    public boolean isPathStyleAccess() {
        return pathStyleAccess;
    }

    public void setPathStyleAccess(boolean pathStyleAccess) {
        this.pathStyleAccess = pathStyleAccess;
    }

    public String getPublicBaseUrl() {
        return publicBaseUrl;
    }

    public void setPublicBaseUrl(String publicBaseUrl) {
        this.publicBaseUrl = publicBaseUrl;
    }
}
