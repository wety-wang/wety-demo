package com.wety.demo.module.file.storage;

import com.wety.demo.common.exception.CustomException;
import jakarta.annotation.PreDestroy;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3ClientBuilder;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;

/**
 * 基于 AWS S3 SDK v2 的对象存储实现（兼容 MinIO / 阿里云 OSS / 腾讯云 COS）。
 *
 * @author wety
 */
@Service
@ConditionalOnProperty(name = "application.upload.storage-type", havingValue = "s3")
public class S3FileStorageService implements FileStorageService {

    private static final Logger log = LoggerFactory.getLogger(S3FileStorageService.class);

    private final S3Properties properties;
    private volatile S3Client s3Client;
    private final boolean ownClient;

    @Autowired
    public S3FileStorageService(S3Properties properties) {
        this.properties = properties;
        this.ownClient = true;
    }

    /**
     * 仅供单元测试注入 Mock {@link S3Client} 使用。
     */
    S3FileStorageService(S3Properties properties, S3Client s3Client) {
        this.properties = properties;
        this.s3Client = s3Client;
        this.ownClient = false;
    }

    @Override
    public String store(MultipartFile file, String relativePath) {
        if (file == null || file.isEmpty()) {
            throw new CustomException("上传文件不能为空", 400);
        }
        String objectKey = normalizeSafeObjectKey(relativePath);
        String bucket = requireBucket();
        try (InputStream inputStream = file.getInputStream()) {
            PutObjectRequest request = PutObjectRequest.builder()
                    .bucket(bucket)
                    .key(objectKey)
                    .contentType(StringUtils.defaultIfBlank(file.getContentType(), "application/octet-stream"))
                    .contentLength(file.getSize())
                    .build();
            getClient().putObject(request, RequestBody.fromInputStream(inputStream, file.getSize()));
            return "s3://" + bucket + "/" + objectKey;
        } catch (IOException ex) {
            log.error("读取上传文件流失败，objectKey={}", objectKey, ex);
            throw new CustomException("文件保存失败", 500);
        } catch (CustomException ex) {
            throw ex;
        } catch (Exception ex) {
            log.error("S3 对象存储上传失败，bucket={}, objectKey={}", bucket, objectKey, ex);
            throw new CustomException("对象存储上传失败", 500);
        }
    }

    @Override
    public InputStream loadAsStream(String relativePath) {
        String objectKey = normalizeSafeObjectKey(relativePath);
        String bucket = requireBucket();
        try {
            GetObjectRequest request = GetObjectRequest.builder()
                    .bucket(bucket)
                    .key(objectKey)
                    .build();
            return getClient().getObject(request);
        } catch (NoSuchKeyException ex) {
            throw new CustomException("文件不存在或已删除", 404);
        } catch (Exception ex) {
            log.error("S3 对象读取失败，bucket={}, objectKey={}", bucket, objectKey, ex);
            throw new CustomException("文件读取失败", 500);
        }
    }

    @Override
    public boolean delete(String relativePath) {
        String objectKey = normalizeSafeObjectKey(relativePath);
        String bucket = requireBucket();
        try {
            DeleteObjectRequest request = DeleteObjectRequest.builder()
                    .bucket(bucket)
                    .key(objectKey)
                    .build();
            getClient().deleteObject(request);
            return true;
        } catch (Exception ex) {
            log.error("S3 对象删除失败，bucket={}, objectKey={}", bucket, objectKey, ex);
            throw new CustomException("文件删除失败", 500);
        }
    }

    @Override
    public String storageType() {
        return "S3";
    }

    @Override
    public String bucketName() {
        return StringUtils.trimToNull(properties.getBucket());
    }

    /**
     * 规范化并校验对象键，拒绝空路径、空字节、绝对路径及 {@code ..} 路径穿越。
     */
    public String normalizeSafeObjectKey(String relativePath) {
        if (StringUtils.isBlank(relativePath) || relativePath.indexOf('\0') >= 0) {
            throw new CustomException("非法的文件路径", 400);
        }
        String normalized = relativePath.trim().replace('\\', '/');
        while (normalized.startsWith("/")) {
            normalized = normalized.substring(1);
        }
        if (StringUtils.isBlank(normalized) || normalized.contains("..")) {
            throw new CustomException("非法的文件路径", 400);
        }
        return normalized;
    }

    private String requireBucket() {
        if (properties == null || StringUtils.isBlank(properties.getBucket())) {
            throw new CustomException("未配置 S3 存储桶名称", 500);
        }
        return properties.getBucket().trim();
    }

    private S3Client getClient() {
        if (s3Client != null) {
            return s3Client;
        }
        synchronized (this) {
            if (s3Client == null) {
                if (StringUtils.isBlank(properties.getAccessKey()) || StringUtils.isBlank(properties.getSecretKey())) {
                    throw new CustomException("未配置 S3 AccessKey 或 SecretKey", 500);
                }
                S3ClientBuilder builder = S3Client.builder()
                        .region(Region.of(StringUtils.defaultIfBlank(properties.getRegion(), "us-east-1")))
                        .credentialsProvider(StaticCredentialsProvider.create(
                                AwsBasicCredentials.create(properties.getAccessKey().trim(), properties.getSecretKey().trim())))
                        .serviceConfiguration(S3Configuration.builder()
                                .pathStyleAccessEnabled(properties.isPathStyleAccess())
                                .build());
                if (StringUtils.isNotBlank(properties.getEndpoint())) {
                    builder.endpointOverride(URI.create(properties.getEndpoint().trim()));
                }
                s3Client = builder.build();
            }
            return s3Client;
        }
    }

    @PreDestroy
    public void destroy() {
        if (ownClient && s3Client != null) {
            s3Client.close();
        }
    }
}
