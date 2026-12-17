package com.wety.demo.module.file.storage;

import com.wety.demo.common.exception.CustomException;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;

/**
 * 基于本地磁盘的默认文件存储实现。
 *
 * <p>所有读写与删除操作前均执行基准目录规范化与 {@code startsWith} 校验，严格防御目录穿越。</p>
 *
 * @author wety
 */
@Service
@ConditionalOnProperty(name = "application.upload.storage-type", havingValue = "local", matchIfMissing = true)
public class LocalFileStorageService implements FileStorageService {

    private static final Logger log = LoggerFactory.getLogger(LocalFileStorageService.class);

    private final Path baseDir;

    public LocalFileStorageService(@Value("${application.upload.base-dir:static/upload}") String baseDirConfig) {
        String configured = StringUtils.defaultIfBlank(baseDirConfig, "static/upload").trim();
        this.baseDir = Paths.get(configured).toAbsolutePath().normalize();
    }

    /**
     * 将上传文件保存至 {@code baseDir/relativePath}。
     *
     * @param file         上传文件
     * @param relativePath 相对路径
     * @return 规范化后的绝对存储路径字符串
     */
    @Override
    public String store(MultipartFile file, String relativePath) {
        if (file == null || file.isEmpty()) {
            throw new CustomException("上传文件不能为空", 400);
        }
        Path targetPath = resolveSafePath(relativePath);
        try {
            Path parent = targetPath.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            try (InputStream inputStream = file.getInputStream()) {
                Files.copy(inputStream, targetPath, StandardCopyOption.REPLACE_EXISTING);
            }
            return targetPath.toString();
        } catch (IOException ex) {
            log.error("本地文件存储失败，targetPath={}", targetPath, ex);
            throw new CustomException("文件保存失败", 500);
        }
    }

    /**
     * 校验相对路径并打开只读输入流。
     *
     * @param relativePath 相对路径
     * @return 文件输入流
     */
    @Override
    public InputStream loadAsStream(String relativePath) {
        Path targetPath = resolveSafePath(relativePath);
        if (!Files.exists(targetPath) || !Files.isRegularFile(targetPath) || !Files.isReadable(targetPath)) {
            throw new CustomException("文件不存在或不可读取", 404);
        }
        try {
            return Files.newInputStream(targetPath);
        } catch (IOException ex) {
            log.error("打开本地文件流失败，targetPath={}", targetPath, ex);
            throw new CustomException("文件读取失败", 500);
        }
    }

    /**
     * 安全删除指定相对路径文件。
     *
     * @param relativePath 相对路径
     * @return 是否实际删除了文件
     */
    @Override
    public boolean delete(String relativePath) {
        Path targetPath = resolveSafePath(relativePath);
        try {
            return Files.deleteIfExists(targetPath);
        } catch (IOException ex) {
            log.error("删除本地文件失败，targetPath={}", targetPath, ex);
            throw new CustomException("文件删除失败", 500);
        }
    }

    /**
     * 解析并严格校验相对路径是否落于基准目录之内，拒绝空路径、空字节、绝对路径及 {@code ..} 穿越。
     *
     * @param relativePath 相对路径
     * @return 规范化后的安全目标路径
     */
    public Path resolveSafePath(String relativePath) {
        if (StringUtils.isBlank(relativePath) || relativePath.indexOf('\0') >= 0) {
            throw new CustomException("非法的文件路径", 400);
        }
        String normalizedInput = relativePath.trim().replace('\\', '/');
        while (normalizedInput.startsWith("/")) {
            normalizedInput = normalizedInput.substring(1);
        }
        if (StringUtils.isBlank(normalizedInput)) {
            throw new CustomException("非法的文件路径", 400);
        }
        Path candidate = Paths.get(normalizedInput);
        if (candidate.isAbsolute()) {
            throw new CustomException("非法的文件路径", 400);
        }
        Path resolved = baseDir.resolve(candidate).normalize();
        if (!resolved.startsWith(baseDir) || resolved.equals(baseDir)) {
            throw new CustomException("检测到非法目录穿越路径", 400);
        }
        return resolved;
    }

    /**
     * 获取当前存储基准目录的绝对规范路径。
     *
     * @return 基准目录 Path
     */
    public Path getBaseDir() {
        return baseDir;
    }
}
