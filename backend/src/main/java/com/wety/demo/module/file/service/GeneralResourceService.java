package com.wety.demo.module.file.service;

import com.wety.demo.common.constant.GlobalConst;
import com.wety.demo.common.entity.AccountEntity;
import com.wety.demo.common.entity.GeneralResourceEntity;
import com.wety.demo.common.entity.GeneralResourceEntityRepository;
import com.wety.demo.common.exception.CustomException;
import com.wety.demo.common.response.PageResult;
import com.wety.demo.common.util.UUIDGenerator;
import com.wety.demo.core.datascope.DataScope;
import com.wety.demo.core.datascope.DataScopeChecker;
import com.wety.demo.core.misc.AppThreadLocal;
import com.wety.demo.module.file.dto.GeneralResourcePageQueryDTO;
import com.wety.demo.module.file.dto.PresignUploadRequestDTO;
import com.wety.demo.module.file.storage.FileStorageService;
import com.wety.demo.module.file.vo.GeneralResourceVO;
import com.wety.demo.module.file.vo.PresignedUrlVO;
import com.wety.demo.module.user.constant.AccountTypeConst;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletResponse;
import org.apache.commons.io.IOUtils;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.Date;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 通用文件资源服务（集成扩展名白名单、魔数/ContentType 校验、存储抽象及下载鉴权）。
 *
 * @author wety
 */
@Service
@Transactional(readOnly = true)
public class GeneralResourceService {

    private static final Logger log = LoggerFactory.getLogger(GeneralResourceService.class);

    private static final Set<String> ALLOWED_SORT_COLUMNS = Set.of(
            "id", "original", "storageType", "fileSize", "extension", "createTime"
    );

    private static final DateTimeFormatter SUBDIR_FORMATTER = DateTimeFormatter.ofPattern("yyMMdd");

    private static final String DEFAULT_ALLOWED_EXTENSIONS =
            "jpg,jpeg,png,gif,webp,bmp,pdf,doc,docx,xls,xlsx,ppt,pptx,txt,csv,zip,rar,7z";

    /** 无论配置如何均严格禁止的危险脚本/可执行扩展名。 */
    private static final Set<String> FORBIDDEN_EXTENSIONS = Set.of(
            "html", "htm", "xhtml", "svg", "svgz", "js", "mjs", "cjs",
            "jsp", "jspx", "asp", "aspx", "php", "phtml", "cgi", "pl", "py", "rb",
            "exe", "dll", "so", "sh", "bash", "bat", "cmd", "ps1", "vbs", "jar", "war", "class"
    );

    /** 严格禁止的危险 Content-Type。 */
    private static final Set<String> FORBIDDEN_CONTENT_TYPES = Set.of(
            "text/html", "application/xhtml+xml", "image/svg+xml",
            "text/javascript", "application/javascript", "application/x-javascript"
    );

    private static final Map<String, Set<String>> EXPECTED_CONTENT_TYPES = Map.ofEntries(
            Map.entry("jpg", Set.of("image/jpeg", "image/jpg", "image/pjpeg")),
            Map.entry("jpeg", Set.of("image/jpeg", "image/jpg", "image/pjpeg")),
            Map.entry("png", Set.of("image/png", "image/x-png")),
            Map.entry("gif", Set.of("image/gif")),
            Map.entry("webp", Set.of("image/webp")),
            Map.entry("bmp", Set.of("image/bmp", "image/x-ms-bmp")),
            Map.entry("pdf", Set.of("application/pdf")),
            Map.entry("zip", Set.of("application/zip", "application/x-zip-compressed", "application/x-zip", "multipart/x-zip")),
            Map.entry("txt", Set.of("text/plain")),
            Map.entry("csv", Set.of("text/csv", "text/plain", "application/csv", "application/vnd.ms-excel"))
    );

    @Resource
    private GeneralResourceEntityRepository generalResourceEntityRepository;

    @Resource
    private FileStorageService fileStorageService;

    @Resource
    private DataScopeChecker dataScopeChecker;

    @Value("${application.upload.host:}")
    private String serverHost = "";

    @Value("${application.upload.allowed-extensions:" + DEFAULT_ALLOWED_EXTENSIONS + "}")
    private String allowedExtensionsConfig = DEFAULT_ALLOWED_EXTENSIONS;

    /**
     * 安全上传文件并持久化资源元数据。
     *
     * @param file 上传文件
     * @return 上传后的资源 VO
     */
    @Transactional(rollbackFor = Exception.class)
    public GeneralResourceVO upload(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new CustomException("上传文件不能为空", 400);
        }

        String originalFilename = sanitizeOriginalFilename(file.getOriginalFilename());
        String extension = extractAndValidateExtension(originalFilename);
        validateContentType(extension, file.getContentType());
        validateMagicBytes(extension, file);

        String subdir = LocalDate.now().format(SUBDIR_FORMATTER);
        String resourceCode = UUIDGenerator.generatorUUID();
        String storedFileName = UUIDGenerator.generatorUUID() + "." + extension;
        String relativePath = subdir + "/" + storedFileName;

        String absolutePath = fileStorageService.store(file, relativePath);
        log.info("[文件上传] 保存完成，code={}, relativePath={}", resourceCode, relativePath);

        Date now = new Date();
        AccountEntity currentAccount = AppThreadLocal.getInstance().getCurrentAccount();

        GeneralResourceEntity entity = new GeneralResourceEntity();
        entity.setCode(resourceCode);
        entity.setName(storedFileName);
        entity.setUri("/upload/" + relativePath);
        entity.setOriginal(originalFilename);
        entity.setPath(relativePath);
        entity.setAbsolutePath(absolutePath);
        entity.setStorageType(fileStorageService.storageType());
        entity.setBucketName(fileStorageService.bucketName());
        entity.setObjectKey(relativePath);
        entity.setFileSize(file.getSize());
        entity.setContentType(StringUtils.abbreviate(StringUtils.trimToNull(file.getContentType()), 120));
        entity.setExtension(extension);
        entity.setDeleted(GlobalConst.NOT);
        if (currentAccount != null && StringUtils.isNotBlank(currentAccount.getCode())) {
            entity.setOwnerCode(currentAccount.getCode());
            entity.setCreateUser(currentAccount.getCode());
        }
        entity.setCreateTime(now);
        entity.setUpdateTime(now);
        generalResourceEntityRepository.save(entity);

        return new GeneralResourceVO(entity, serverHost);
    }

    /**
     * 生成 S3 预签名直传 URL 并预登记资源元数据（暂未绑定业务归属 {@code ownerCode}，超时将被清理任务回收）。
     *
     * @param dto 预签名直传请求参数
     * @return 预签名直传响应
     */
    @Transactional(rollbackFor = Exception.class)
    public PresignedUrlVO createPresignedUpload(PresignUploadRequestDTO dto) {
        if (!fileStorageService.supportsPresignedUrl()) {
            throw new CustomException("当前文件存储模式不支持预签名直传", 400);
        }
        String originalFilename = sanitizeOriginalFilename(dto.getFileName());
        String extension = extractAndValidateExtension(originalFilename);
        validateContentType(extension, dto.getContentType());

        long ttlSeconds = dto.getTtlSeconds() != null ? dto.getTtlSeconds() : 600L;
        ttlSeconds = Math.min(Math.max(ttlSeconds, 60L), 3600L);

        String subdir = LocalDate.now().format(SUBDIR_FORMATTER);
        String resourceCode = UUIDGenerator.generatorUUID();
        String storedFileName = UUIDGenerator.generatorUUID() + "." + extension;
        String relativePath = subdir + "/" + storedFileName;

        String presignedUrl = fileStorageService.createPresignedPutUrl(
                relativePath, dto.getContentType(), Duration.ofSeconds(ttlSeconds));

        Date now = new Date();
        AccountEntity currentAccount = AppThreadLocal.getInstance().getCurrentAccount();

        GeneralResourceEntity entity = new GeneralResourceEntity();
        entity.setCode(resourceCode);
        entity.setName(storedFileName);
        entity.setUri("/upload/" + relativePath);
        entity.setOriginal(originalFilename);
        entity.setPath(relativePath);
        entity.setAbsolutePath("s3://" + StringUtils.defaultIfBlank(fileStorageService.bucketName(), "") + "/" + relativePath);
        entity.setStorageType(fileStorageService.storageType());
        entity.setBucketName(fileStorageService.bucketName());
        entity.setObjectKey(relativePath);
        entity.setFileSize(dto.getFileSize() != null ? dto.getFileSize() : 0L);
        entity.setContentType(StringUtils.abbreviate(StringUtils.trimToNull(dto.getContentType()), 120));
        entity.setExtension(extension);
        entity.setDeleted(GlobalConst.NOT);
        if (currentAccount != null && StringUtils.isNotBlank(currentAccount.getCode())) {
            entity.setCreateUser(currentAccount.getCode());
        }
        entity.setCreateTime(now);
        entity.setUpdateTime(now);
        generalResourceEntityRepository.save(entity);

        PresignedUrlVO vo = new PresignedUrlVO();
        vo.setResourceCode(resourceCode);
        vo.setPresignedUrl(presignedUrl);
        vo.setStorageType(fileStorageService.storageType());
        vo.setObjectKey(relativePath);
        vo.setExpiresInSeconds(ttlSeconds);
        return vo;
    }

    /**
     * 为已有 S3 资源生成带访问权限校验的预签名下载 URL。
     *
     * @param code 资源业务编码
     * @return 预签名下载响应
     */
    public PresignedUrlVO createPresignedDownload(String code) {
        if (StringUtils.isBlank(code)) {
            throw new CustomException("资源编码不能为空", 400);
        }
        if (!fileStorageService.supportsPresignedUrl()) {
            throw new CustomException("当前文件存储模式不支持预签名下载", 400);
        }
        GeneralResourceEntity entity = generalResourceEntityRepository.findByCodeAndDeleted(code.trim(), GlobalConst.NOT)
                .orElseThrow(() -> new CustomException("资源不存在[" + code + "]", 404));
        assertDownloadAccessible(entity);

        String relativePath = normalizeStorageRelativePath(StringUtils.defaultIfBlank(entity.getObjectKey(), entity.getPath()));
        long ttlSeconds = 600L;
        String presignedUrl = fileStorageService.createPresignedGetUrl(relativePath, Duration.ofSeconds(ttlSeconds));

        PresignedUrlVO vo = new PresignedUrlVO();
        vo.setResourceCode(entity.getCode());
        vo.setPresignedUrl(presignedUrl);
        vo.setStorageType(entity.getStorageType());
        vo.setObjectKey(relativePath);
        vo.setExpiresInSeconds(ttlSeconds);
        return vo;
    }

    /**
     * 清理超过指定小时数仍未绑定业务归属（{@code ownerCode} 为空）的孤儿临时文件。
     *
     * @param expireHours 超时小时数（小于等于 0 时回退默认 24 小时）
     * @return 实际清理数量
     */
    @Transactional(rollbackFor = Exception.class)
    public int cleanOrphanFiles(int expireHours) {
        int effectiveHours = expireHours > 0 ? expireHours : 24;
        Date cutoff = new Date(System.currentTimeMillis() - effectiveHours * 3600L * 1000L);
        List<GeneralResourceEntity> orphans = generalResourceEntityRepository
                .findAllByOwnerCodeIsNullAndDeletedAndCreateTimeBefore(GlobalConst.NOT, cutoff);
        if (CollectionUtils.isEmpty(orphans)) {
            return 0;
        }
        Date now = new Date();
        int cleaned = 0;
        for (GeneralResourceEntity orphan : orphans) {
            orphan.setDeleted(GlobalConst.YESI);
            orphan.setUpdateTime(now);
            generalResourceEntityRepository.save(orphan);

            String relativePath = StringUtils.defaultIfBlank(orphan.getObjectKey(), orphan.getPath());
            if (StringUtils.isNotBlank(relativePath)) {
                try {
                    fileStorageService.delete(normalizeStorageRelativePath(relativePath));
                } catch (Exception ex) {
                    log.warn("[孤儿文件清理] 删除底层存储文件失败（数据库已软删），code={}, path={}",
                            orphan.getCode(), relativePath, ex);
                }
            }
            cleaned++;
        }
        return cleaned;
    }

    /**
     * 分页查询未删除的文件资源列表（受数据权限约束）。
     *
     * @param queryDTO 查询条件
     * @return 文件资源分页列表
     */
    @DataScope(deptField = "", userField = "ownerCode")
    public PageResult<GeneralResourceVO> listPageable(GeneralResourcePageQueryDTO queryDTO) {
        GeneralResourcePageQueryDTO safeQuery = queryDTO != null ? queryDTO : new GeneralResourcePageQueryDTO();
        safeQuery.setOriginal(StringUtils.trimToNull(safeQuery.getOriginal()));
        safeQuery.setStorageType(StringUtils.trimToNull(safeQuery.getStorageType()));
        safeQuery.setExtension(StringUtils.trimToNull(safeQuery.getExtension()));
        safeQuery.setDeleted(GlobalConst.NOT);
        if (safeQuery.getPageNumber() == null) {
            safeQuery.setPageNumber(1);
        }
        if (safeQuery.getPageSize() == null) {
            safeQuery.setPageSize(10);
        }
        Pageable pageable = safeQuery.getPageableWithDefault(ALLOWED_SORT_COLUMNS, Sort.Order.desc("createTime"));
        Page<GeneralResourceEntity> page = generalResourceEntityRepository.findAll(safeQuery, pageable);
        return PageResult.of(page, entity -> new GeneralResourceVO(entity, serverHost));
    }

    /**
     * 软删除指定文件资源并清理底层存储对象。
     *
     * @param code 资源业务编码
     */
    @Transactional(rollbackFor = Exception.class)
    public void deleteResource(String code) {
        if (StringUtils.isBlank(code)) {
            throw new CustomException("资源编码不能为空", 400);
        }
        GeneralResourceEntity entity = generalResourceEntityRepository.findByCode(code.trim())
                .filter(item -> !GlobalConst.YESI.equals(item.getDeleted()))
                .orElseThrow(() -> new CustomException("资源不存在或已删除", 404));

        assertDownloadAccessible(entity);
        entity.setDeleted(GlobalConst.YESI);
        entity.setUpdateTime(new Date());
        generalResourceEntityRepository.save(entity);

        String relativePath = StringUtils.defaultIfBlank(entity.getObjectKey(), entity.getPath());
        if (StringUtils.isNotBlank(relativePath)) {
            try {
                fileStorageService.delete(normalizeStorageRelativePath(relativePath));
            } catch (Exception ex) {
                log.warn("删除底层存储文件失败（数据库已完成软删除），code={}, path={}", code, relativePath, ex);
            }
        }
    }

    /**
     * 重新绑定指定业务归属者关联的资源集合。
     *
     * @param ownerCode    归属者编码
     * @param resourceList 资源编码列表（传 null 或空集合表示解绑全部）
     * @return 操作结果
     */
    @Transactional(rollbackFor = Exception.class)
    public String rebindResource(String ownerCode, List<String> resourceList) {
        if (StringUtils.isBlank(ownerCode)) {
            throw new CustomException("归属编码不能为空", 400);
        }
        generalResourceEntityRepository.updateToNullByOwnerCode(ownerCode);
        return bindResource(ownerCode, resourceList);
    }

    /**
     * 批量绑定资源归属者。
     *
     * @param ownerCode    归属者编码
     * @param resourceList 资源编码列表
     * @return 操作结果
     */
    @Transactional(rollbackFor = Exception.class)
    public String bindResource(String ownerCode, List<String> resourceList) {
        if (StringUtils.isBlank(ownerCode)) {
            throw new CustomException("归属编码不能为空", 400);
        }
        if (CollectionUtils.isEmpty(resourceList)) {
            return GlobalConst.SUCCESS;
        }
        Set<String> codeSet = resourceList.stream()
                .filter(StringUtils::isNotBlank)
                .map(String::trim)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        if (codeSet.isEmpty()) {
            return GlobalConst.SUCCESS;
        }

        List<GeneralResourceEntity> entities = generalResourceEntityRepository.findAllByCodeIn(codeSet);
        if (entities.size() != codeSet.size()) {
            throw new CustomException("存在不存在的资源编码", 400);
        }
        Date now = new Date();
        for (GeneralResourceEntity entity : entities) {
            entity.setOwnerCode(ownerCode.trim());
            entity.setUpdateTime(now);
        }
        generalResourceEntityRepository.saveAll(entities);
        return GlobalConst.SUCCESS;
    }

    /**
     * 安全提取文件后缀名（不含点号）。
     *
     * @param fileName 文件名
     * @return 扩展名（无扩展名时返回空字符串）
     */
    public static String getSuffixFileName(String fileName) {
        if (StringUtils.isBlank(fileName)) {
            return "";
        }
        String baseName = extractBaseName(fileName);
        int idx = baseName.lastIndexOf('.');
        if (idx <= 0 || idx == baseName.length() - 1) {
            return "";
        }
        return baseName.substring(idx + 1).toLowerCase(Locale.ROOT);
    }

    /**
     * 下载指定编码的文件资源。
     *
     * <p>先校验资源记录与当前登录用户访问权限，再通过 {@link FileStorageService} 校验路径安全并打开输入流，
     * 确认可读后再写入安全下载响应头，避免异常时响应头已被污染。</p>
     *
     * @param res  HTTP 响应
     * @param code 资源业务编码
     */
    public void download(HttpServletResponse res, String code) {
        if (StringUtils.isBlank(code)) {
            throw new CustomException("资源编码不能为空", 400);
        }
        GeneralResourceEntity entity = generalResourceEntityRepository.findByCode(code.trim())
                .filter(item -> !GlobalConst.YESI.equals(item.getDeleted()))
                .orElseThrow(() -> new CustomException("资源不存在[" + code + "]", 404));

        assertDownloadAccessible(entity);

        String relativePath = normalizeStorageRelativePath(entity.getPath());
        String rawDownloadName = StringUtils.defaultIfBlank(entity.getOriginal(), entity.getName());
        String downloadName = sanitizeHeaderFileName(StringUtils.defaultIfBlank(rawDownloadName, entity.getCode()));
        String encodedFileName = URLEncoder.encode(downloadName, StandardCharsets.UTF_8).replace("+", "%20");

        // 先打开输入流确认文件存在、路径合法且可读，再设置下载响应头
        try (InputStream inputStream = fileStorageService.loadAsStream(relativePath)) {
            res.setContentType("application/octet-stream");
            res.setHeader("X-Content-Type-Options", "nosniff");
            res.setHeader("Content-Disposition", "attachment;filename*=UTF-8''" + encodedFileName);
            OutputStream outputStream = res.getOutputStream();
            IOUtils.copy(inputStream, outputStream);
            outputStream.flush();
        } catch (CustomException ex) {
            throw ex;
        } catch (Exception ex) {
            log.error("文件下载失败，code={}", code, ex);
            throw new CustomException("文件下载失败", 500);
        }
    }

    private void assertDownloadAccessible(GeneralResourceEntity entity) {
        AccountEntity currentAccount = AppThreadLocal.getInstance().getCurrentAccount();
        if (currentAccount == null) {
            throw new CustomException("未登录或无权下载该资源", 401);
        }
        if (isSuperAdmin(currentAccount)) {
            return;
        }
        String ownerCode = entity.getOwnerCode();
        if (StringUtils.isBlank(ownerCode)) {
            // 未绑定业务归属的临时资源：仅上传者本人或历史无创建人兼容记录可访问
            if (StringUtils.isBlank(entity.getCreateUser()) || entity.getCreateUser().equals(currentAccount.getCode())) {
                return;
            }
            throw new CustomException("无权下载该资源", 403);
        }
        if (ownerCode.equals(currentAccount.getCode())) {
            return;
        }
        if (dataScopeChecker != null && dataScopeChecker.isAccessible(null, ownerCode)) {
            return;
        }
        throw new CustomException("无权下载该资源", 403);
    }

    private String sanitizeOriginalFilename(String rawFilename) {
        if (StringUtils.isBlank(rawFilename) || rawFilename.indexOf('\0') >= 0) {
            throw new CustomException("文件名不能为空或包含非法字符", 400);
        }
        String baseName = extractBaseName(rawFilename).trim();
        if (StringUtils.isBlank(baseName) || ".".equals(baseName) || "..".equals(baseName)) {
            throw new CustomException("文件名非法", 400);
        }
        return baseName;
    }

    private static String extractBaseName(String rawName) {
        String normalized = rawName.replace('\\', '/');
        int lastSlash = normalized.lastIndexOf('/');
        return lastSlash >= 0 ? normalized.substring(lastSlash + 1) : normalized;
    }

    private String extractAndValidateExtension(String filename) {
        String ext = getSuffixFileName(filename);
        if (StringUtils.isBlank(ext)) {
            throw new CustomException("不支持无扩展名的文件上传", 400);
        }
        if (FORBIDDEN_EXTENSIONS.contains(ext)) {
            throw new CustomException("出于安全原因禁止上传该类型文件: " + ext, 400);
        }
        Set<String> allowedSet = parseAllowedExtensions();
        if (!allowedSet.contains(ext)) {
            throw new CustomException("不支持的文件扩展名: " + ext, 400);
        }
        return ext;
    }

    private Set<String> parseAllowedExtensions() {
        String raw = StringUtils.defaultIfBlank(allowedExtensionsConfig, DEFAULT_ALLOWED_EXTENSIONS);
        return Arrays.stream(raw.split(","))
                .map(String::trim)
                .filter(StringUtils::isNotBlank)
                .map(ext -> ext.toLowerCase(Locale.ROOT))
                .filter(ext -> !FORBIDDEN_EXTENSIONS.contains(ext))
                .collect(Collectors.toSet());
    }

    private void validateContentType(String ext, String rawContentType) {
        if (StringUtils.isBlank(rawContentType)) {
            return;
        }
        String mediaType = rawContentType.split(";")[0].trim().toLowerCase(Locale.ROOT);
        if (FORBIDDEN_CONTENT_TYPES.contains(mediaType)) {
            throw new CustomException("禁止上传的 Content-Type: " + mediaType, 400);
        }
        if ("application/octet-stream".equals(mediaType)) {
            return;
        }
        Set<String> expected = EXPECTED_CONTENT_TYPES.get(ext);
        if (expected != null && !expected.contains(mediaType)) {
            throw new CustomException("文件 Content-Type 与扩展名不匹配: " + mediaType, 400);
        }
    }

    private void validateMagicBytes(String ext, MultipartFile file) {
        byte[] header = new byte[16];
        int read;
        try (InputStream is = file.getInputStream()) {
            read = is.read(header);
        } catch (IOException ex) {
            throw new CustomException("读取上传文件内容失败", 400);
        }
        if (read <= 0) {
            throw new CustomException("上传文件内容为空", 400);
        }

        boolean valid = switch (ext) {
            case "jpg", "jpeg" -> read >= 3
                    && (header[0] & 0xFF) == 0xFF
                    && (header[1] & 0xFF) == 0xD8
                    && (header[2] & 0xFF) == 0xFF;
            case "png" -> read >= 8
                    && (header[0] & 0xFF) == 0x89 && header[1] == 0x50
                    && header[2] == 0x4E && header[3] == 0x47
                    && header[4] == 0x0D && header[5] == 0x0A
                    && header[6] == 0x1A && header[7] == 0x0A;
            case "gif" -> read >= 6
                    && header[0] == 'G' && header[1] == 'I' && header[2] == 'F'
                    && header[3] == '8' && (header[4] == '7' || header[4] == '9') && header[5] == 'a';
            case "bmp" -> read >= 2 && header[0] == 'B' && header[1] == 'M';
            case "webp" -> read >= 12
                    && header[0] == 'R' && header[1] == 'I' && header[2] == 'F' && header[3] == 'F'
                    && header[8] == 'W' && header[9] == 'E' && header[10] == 'B' && header[11] == 'P';
            case "pdf" -> read >= 5
                    && header[0] == '%' && header[1] == 'P' && header[2] == 'D'
                    && header[3] == 'F' && header[4] == '-';
            case "zip", "docx", "xlsx", "pptx" -> read >= 4
                    && header[0] == 'P' && header[1] == 'K'
                    && ((header[2] == 0x03 && header[3] == 0x04)
                    || (header[2] == 0x05 && header[3] == 0x06)
                    || (header[2] == 0x07 && header[3] == 0x08));
            case "rar" -> read >= 4
                    && header[0] == 'R' && header[1] == 'a' && header[2] == 'r' && header[3] == '!';
            case "7z" -> read >= 6
                    && (header[0] & 0xFF) == 0x37 && (header[1] & 0xFF) == 0x7A
                    && (header[2] & 0xFF) == 0xBC && (header[3] & 0xFF) == 0xAF
                    && (header[4] & 0xFF) == 0x27 && (header[5] & 0xFF) == 0x1C;
            default -> true;
        };
        if (!valid) {
            throw new CustomException("文件内容与扩展名不匹配（文件头校验失败）: " + ext, 400);
        }
    }

    private String normalizeStorageRelativePath(String storedPath) {
        if (StringUtils.isBlank(storedPath)) {
            throw new CustomException("文件路径无效", 400);
        }
        String normalized = storedPath.trim().replace('\\', '/');
        // 兼容历史数据中以 static/upload/ 开头的相对路径
        if (normalized.startsWith("static/upload/")) {
            normalized = normalized.substring("static/upload/".length());
        } else if (normalized.startsWith("/static/upload/")) {
            normalized = normalized.substring("/static/upload/".length());
        }
        return normalized;
    }

    private String sanitizeHeaderFileName(String rawName) {
        return rawName.replace("\r", "").replace("\n", "");
    }

    private boolean isSuperAdmin(AccountEntity account) {
        return GlobalConst.YESI.equals(account.getSuperAdmin())
                || AccountTypeConst.ADMIN.equals(account.getType());
    }
}
