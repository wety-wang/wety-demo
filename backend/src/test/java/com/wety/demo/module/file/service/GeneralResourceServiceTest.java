package com.wety.demo.module.file.service;

import com.wety.demo.common.constant.GlobalConst;
import com.wety.demo.common.entity.AccountEntity;
import com.wety.demo.common.entity.GeneralResourceEntity;
import com.wety.demo.common.entity.GeneralResourceEntityRepository;
import com.wety.demo.common.exception.CustomException;
import com.wety.demo.core.datascope.DataScopeChecker;
import com.wety.demo.core.misc.AppThreadLocal;
import com.wety.demo.module.file.dto.PresignUploadRequestDTO;
import com.wety.demo.module.file.storage.FileStorageService;
import com.wety.demo.module.file.storage.LocalFileStorageService;
import com.wety.demo.module.file.vo.GeneralResourceVO;
import com.wety.demo.module.file.vo.PresignedUrlVO;
import com.wety.demo.module.user.constant.AccountTypeConst;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@link GeneralResourceService} 与 {@link LocalFileStorageService} 安全与存储单元测试。
 */
@ExtendWith(MockitoExtension.class)
class GeneralResourceServiceTest {

    private static final byte[] PNG_BYTES = new byte[]{
            (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A,
            0x00, 0x00, 0x00, 0x0D, 0x49, 0x48, 0x44, 0x52
    };

    @TempDir
    Path tempDir;

    @Mock
    private GeneralResourceEntityRepository generalResourceEntityRepository;

    @Mock
    private DataScopeChecker dataScopeChecker;

    private LocalFileStorageService localFileStorageService;
    private GeneralResourceService generalResourceService;

    @BeforeEach
    void setUp() {
        localFileStorageService = new LocalFileStorageService(tempDir.toString());
        generalResourceService = new GeneralResourceService();
        ReflectionTestUtils.setField(generalResourceService, "generalResourceEntityRepository", generalResourceEntityRepository);
        ReflectionTestUtils.setField(generalResourceService, "fileStorageService", localFileStorageService);
        ReflectionTestUtils.setField(generalResourceService, "dataScopeChecker", dataScopeChecker);
        ReflectionTestUtils.setField(generalResourceService, "serverHost", "http://127.0.0.1:6676");

        AccountEntity account = new AccountEntity();
        account.setCode("acc-uploader");
        account.setType(AccountTypeConst.NORMAL);
        account.setSuperAdmin(GlobalConst.NOT);
        AppThreadLocal.getInstance().putCurrentAccount(account);
    }

    @AfterEach
    void tearDown() {
        AppThreadLocal.getInstance().removeBinding();
    }

    @Test
    void upload_shouldRejectHtmlAndSvgAndSpoofedFiles() {
        MockMultipartFile htmlFile = new MockMultipartFile(
                "file", "xss.html", "text/html", "<script>alert(1)</script>".getBytes(StandardCharsets.UTF_8));
        assertThrows(CustomException.class, () -> generalResourceService.upload(htmlFile));

        MockMultipartFile svgFile = new MockMultipartFile(
                "file", "xss.svg", "image/svg+xml", "<svg onload='alert(1)'/>".getBytes(StandardCharsets.UTF_8));
        assertThrows(CustomException.class, () -> generalResourceService.upload(svgFile));

        MockMultipartFile noExtFile = new MockMultipartFile(
                "file", "README", "text/plain", "hello".getBytes(StandardCharsets.UTF_8));
        assertThrows(CustomException.class, () -> generalResourceService.upload(noExtFile));

        // 伪造扩展名（HTML 内容伪装为 .png）应被魔数校验拦截
        MockMultipartFile spoofedPng = new MockMultipartFile(
                "file", "fake.png", "image/png", "<html>not-a-png</html>".getBytes(StandardCharsets.UTF_8));
        assertThrows(CustomException.class, () -> generalResourceService.upload(spoofedPng));
    }

    @Test
    void localFileStorageService_shouldBlockPathTraversal() {
        assertThrows(CustomException.class, () -> localFileStorageService.resolveSafePath("../etc/passwd"));
        assertThrows(CustomException.class, () -> localFileStorageService.resolveSafePath("261217/../../secret.txt"));
        assertThrows(CustomException.class, () -> localFileStorageService.resolveSafePath("..\\evil.txt"));
        assertThrows(CustomException.class, () -> localFileStorageService.resolveSafePath("test\0.txt"));
    }

    @Test
    void uploadAndDownload_shouldStoreAndDownloadPngAndTextSafely() throws Exception {
        MockMultipartFile pngFile = new MockMultipartFile("file", "avatar.png", "image/png", PNG_BYTES);
        GeneralResourceVO pngVo = generalResourceService.upload(pngFile);

        ArgumentCaptor<GeneralResourceEntity> captor = ArgumentCaptor.forClass(GeneralResourceEntity.class);
        verify(generalResourceEntityRepository).save(captor.capture());
        GeneralResourceEntity savedEntity = captor.getValue();

        assertEquals("acc-uploader", savedEntity.getOwnerCode());
        assertEquals("avatar.png", savedEntity.getOriginal());
        assertTrue(savedEntity.getUri().startsWith("/upload/"));
        assertTrue(Files.exists(localFileStorageService.resolveSafePath(savedEntity.getPath())));
        assertNotNull(pngVo.getCode());

        // 同一上传者下载应成功，并写入安全响应头
        when(generalResourceEntityRepository.findByCode(savedEntity.getCode()))
                .thenReturn(Optional.of(savedEntity));
        MockHttpServletResponse response = new MockHttpServletResponse();
        generalResourceService.download(response, savedEntity.getCode());

        assertEquals("application/octet-stream", response.getContentType());
        assertEquals("nosniff", response.getHeader("X-Content-Type-Options"));
        assertTrue(response.getHeader("Content-Disposition").contains("attachment;filename*=UTF-8''avatar.png"));
        assertArrayEquals(PNG_BYTES, response.getContentAsByteArray());

        // 文本文件上传测试
        MockMultipartFile txtFile = new MockMultipartFile(
                "file", "notes.txt", "text/plain", "hello world".getBytes(StandardCharsets.UTF_8));
        GeneralResourceVO txtVo = generalResourceService.upload(txtFile);
        assertTrue(txtVo.getName().endsWith(".txt"));
    }

    @Test
    void download_shouldRejectUnauthorizedUserAndAvoidPollutingHeadersWhenFileMissing() {
        GeneralResourceEntity entity = new GeneralResourceEntity();
        entity.setCode("res-1");
        entity.setName("missing.txt");
        entity.setOriginal("missing.txt");
        entity.setPath("../outside/secret.txt");
        entity.setOwnerCode("acc-owner");

        when(generalResourceEntityRepository.findByCode("res-1")).thenReturn(Optional.of(entity));

        // 其他无权用户下载应被拒绝
        AccountEntity otherUser = new AccountEntity();
        otherUser.setCode("acc-other");
        otherUser.setType(AccountTypeConst.NORMAL);
        otherUser.setSuperAdmin(GlobalConst.NOT);
        AppThreadLocal.getInstance().putCurrentAccount(otherUser);
        when(dataScopeChecker.isAccessible(null, "acc-owner")).thenReturn(false);

        MockHttpServletResponse deniedResponse = new MockHttpServletResponse();
        CustomException deniedEx = assertThrows(CustomException.class,
                () -> generalResourceService.download(deniedResponse, "res-1"));
        assertEquals(403, deniedEx.getCode());
        assertNull(deniedResponse.getHeader("Content-Disposition"));

        // 超管访问含穿越路径的资源时，应在设置响应头前抛出异常
        AccountEntity admin = new AccountEntity();
        admin.setCode("acc-admin");
        admin.setSuperAdmin(GlobalConst.YESI);
        AppThreadLocal.getInstance().putCurrentAccount(admin);

        MockHttpServletResponse traversalResponse = new MockHttpServletResponse();
        CustomException traversalEx = assertThrows(CustomException.class,
                () -> generalResourceService.download(traversalResponse, "res-1"));
        assertEquals(400, traversalEx.getCode());
        assertNull(traversalResponse.getHeader("Content-Disposition"));
    }

    @Test
    void rebindResource_shouldUseBatchQueryAndRejectMissingCode() {
        GeneralResourceEntity r1 = new GeneralResourceEntity();
        r1.setCode("c1");
        when(generalResourceEntityRepository.findAllByCodeIn(Set.of("c1", "c2")))
                .thenReturn(java.util.Collections.singletonList(r1));

        assertThrows(CustomException.class,
                () -> generalResourceService.rebindResource("biz-1", Arrays.asList("c1", "c2")));
        verify(generalResourceEntityRepository).updateToNullByOwnerCode("biz-1");
    }

    @Test
    void cleanOrphanFiles_shouldSoftDeleteExpiredUnboundResourcesAndUnderlyingFiles() throws Exception {
        Path orphanFile = tempDir.resolve("261218/orphan.png");
        Files.createDirectories(orphanFile.getParent());
        Files.write(orphanFile, PNG_BYTES);

        GeneralResourceEntity orphan = new GeneralResourceEntity();
        orphan.setCode("res-orphan");
        orphan.setPath("261218/orphan.png");
        orphan.setObjectKey("261218/orphan.png");
        orphan.setDeleted(GlobalConst.NOT);
        orphan.setCreateTime(new Date(System.currentTimeMillis() - 48 * 3600L * 1000L));

        when(generalResourceEntityRepository.findAllByOwnerCodeIsNullAndDeletedAndCreateTimeBefore(
                org.mockito.ArgumentMatchers.eq(GlobalConst.NOT), any(Date.class)))
                .thenReturn(List.of(orphan));

        int cleaned = generalResourceService.cleanOrphanFiles(24);
        assertEquals(1, cleaned);
        assertEquals(GlobalConst.YESI, orphan.getDeleted());
        assertTrue(!Files.exists(orphanFile));
        verify(generalResourceEntityRepository).save(orphan);
    }

    @Test
    void presignUploadAndDownload_shouldRejectLocalAndWorkForS3Driver() {
        PresignUploadRequestDTO request = new PresignUploadRequestDTO();
        request.setFileName("report.pdf");
        request.setContentType("application/pdf");
        request.setFileSize(1024L);

        // 本地存储驱动应明确提示不支持预签名直传
        assertThrows(CustomException.class, () -> generalResourceService.createPresignedUpload(request));

        // 切换为支持预签名的存储驱动后应完成白名单校验并生成预签名链接
        FileStorageService presignDriver = org.mockito.Mockito.mock(FileStorageService.class);
        when(presignDriver.supportsPresignedUrl()).thenReturn(true);
        when(presignDriver.storageType()).thenReturn("S3");
        when(presignDriver.bucketName()).thenReturn("demo-bucket");
        when(presignDriver.createPresignedPutUrl(any(String.class), org.mockito.ArgumentMatchers.eq("application/pdf"), any(Duration.class)))
                .thenReturn("https://minio.local/demo-bucket/upload-signed");
        when(presignDriver.createPresignedGetUrl(org.mockito.ArgumentMatchers.eq("261218/report.pdf"), any(Duration.class)))
                .thenReturn("https://minio.local/demo-bucket/download-signed");
        ReflectionTestUtils.setField(generalResourceService, "fileStorageService", presignDriver);

        // 危险扩展名仍必须拦截
        PresignUploadRequestDTO evilReq = new PresignUploadRequestDTO();
        evilReq.setFileName("evil.html");
        evilReq.setContentType("text/html");
        assertThrows(CustomException.class, () -> generalResourceService.createPresignedUpload(evilReq));

        PresignedUrlVO uploadVo = generalResourceService.createPresignedUpload(request);
        assertEquals("https://minio.local/demo-bucket/upload-signed", uploadVo.getPresignedUrl());
        assertEquals("S3", uploadVo.getStorageType());

        GeneralResourceEntity existing = new GeneralResourceEntity();
        existing.setCode("res-s3");
        existing.setObjectKey("261218/report.pdf");
        existing.setPath("261218/report.pdf");
        existing.setOwnerCode("acc-uploader");
        existing.setDeleted(GlobalConst.NOT);
        when(generalResourceEntityRepository.findByCodeAndDeleted("res-s3", GlobalConst.NOT))
                .thenReturn(Optional.of(existing));

        PresignedUrlVO downloadVo = generalResourceService.createPresignedDownload("res-s3");
        assertEquals("https://minio.local/demo-bucket/download-signed", downloadVo.getPresignedUrl());
    }
}
