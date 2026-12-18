package com.wety.demo.module.file.storage;

import com.wety.demo.common.exception.CustomException;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.time.Duration;

/**
 * 文件存储抽象接口，隔离本地磁盘、对象存储等底层介质差异。
 *
 * @author wety
 */
public interface FileStorageService {

    /**
     * 将上传文件保存到指定的相对路径下。
     *
     * @param file         上传文件
     * @param relativePath 相对于存储根目录的安全相对路径（如 {@code 261217/uuid.png}）
     * @return 实际存储的规范化路径或标识
     */
    String store(MultipartFile file, String relativePath);

    /**
     * 按相对路径打开文件输入流。
     *
     * @param relativePath 相对路径
     * @return 文件输入流（调用方负责关闭）
     */
    InputStream loadAsStream(String relativePath);

    /**
     * 按相对路径删除文件。
     *
     * @param relativePath 相对路径
     * @return true 表示删除成功，false 表示文件不存在
     */
    boolean delete(String relativePath);

    /**
     * 当前存储驱动标识（如 {@code LOCAL}、{@code S3}）。
     *
     * @return 存储驱动类型
     */
    default String storageType() {
        return "LOCAL";
    }

    /**
     * 当前存储桶名称（本地存储返回 null）。
     *
     * @return 存储桶名称
     */
    default String bucketName() {
        return null;
    }

    /**
     * 当前存储驱动是否支持预签名直传/直下 URL。
     *
     * @return true 表示支持
     */
    default boolean supportsPresignedUrl() {
        return false;
    }

    /**
     * 生成客户端直传对象的预签名 PUT URL。
     *
     * @param relativePath 规范化对象键
     * @param contentType  预期 Content-Type
     * @param ttl          签名有效期
     * @return 预签名上传 URL
     */
    default String createPresignedPutUrl(String relativePath, String contentType, Duration ttl) {
        throw new CustomException("当前文件存储模式不支持预签名直传", 400);
    }

    /**
     * 生成客户端安全下载对象的预签名 GET URL。
     *
     * @param relativePath 规范化对象键
     * @param ttl          签名有效期
     * @return 预签名下载 URL
     */
    default String createPresignedGetUrl(String relativePath, Duration ttl) {
        throw new CustomException("当前文件存储模式不支持预签名下载", 400);
    }
}
