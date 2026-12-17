package com.wety.demo.module.file.storage;

import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;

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
}
