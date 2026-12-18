package com.wety.demo.module.file.controller;

import com.wety.demo.common.dto.UniversalCodeDTO;
import com.wety.demo.core.annotation.LoginOnly;
import com.wety.demo.core.annotation.OperationLog;
import com.wety.demo.core.annotation.RepeatSubmit;
import com.wety.demo.module.auditlog.constant.OperationType;
import com.wety.demo.module.file.dto.PresignUploadRequestDTO;
import com.wety.demo.module.file.service.GeneralResourceService;
import com.wety.demo.module.file.vo.GeneralResourceVO;
import com.wety.demo.module.file.vo.PresignedUrlVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * 通用文件上传与下载接口。
 *
 * @author wety
 */
@RestController
@RequestMapping(value = "/bac/common/file")
@Tag(name = "00-02-00 文件相关接口")
public class GeneralResourceController {

    @Resource
    private GeneralResourceService generalResourceService;

    /**
     * 通用文件上传。
     *
     * @param file 上传文件
     * @return 资源信息 VO
     */
    @LoginOnly
    @PostMapping(value = "/upload")
    @Operation(summary = "00-02-01 上传文件")
    @OperationLog(
            operationType = OperationType.CREATE,
            descriptionTemplate = "'上传文件'"
    )
    public GeneralResourceVO upload(@RequestPart("file") MultipartFile file) {
        return generalResourceService.upload(file);
    }

    /**
     * 富文本编辑器文件上传。
     *
     * @param file 上传文件
     * @return 资源信息 VO
     */
    @LoginOnly
    @PostMapping(value = "/uploadRichText")
    @Operation(summary = "00-02-02 富文本上传文件")
    @OperationLog(
            operationType = OperationType.CREATE,
            descriptionTemplate = "'富文本上传文件'"
    )
    public GeneralResourceVO uploadRichText(@RequestPart("file") MultipartFile file) {
        return generalResourceService.upload(file);
    }

    /**
     * 安全下载文件（校验登录态与资源访问权限）。
     *
     * @param res     HTTP 响应
     * @param codeDTO 资源编码参数
     */
    @LoginOnly
    @PostMapping(value = "/download")
    @Operation(summary = "00-02-03 下载文件")
    @OperationLog(
            operationType = OperationType.QUERY,
            spelKeys = {"dto=codeDTO"},
            descriptionTemplate = "'下载文件：' + #dto.code"
    )
    public void download(HttpServletResponse res, @Valid @RequestBody UniversalCodeDTO codeDTO) {
        generalResourceService.download(res, codeDTO.getCode());
    }

    /**
     * 获取 S3 预签名直传 URL（客户端直传对象存储，降低后端带宽与内存占用）。
     *
     * @param dto 预签名请求参数
     * @return 预签名响应信息
     */
    @LoginOnly
    @RepeatSubmit(intervalMillis = 1000L)
    @PostMapping(value = "/presignUpload")
    @Operation(summary = "00-02-04 获取S3预签名直传URL")
    @OperationLog(
            operationType = OperationType.CREATE,
            spelKeys = {"dto=dto"},
            descriptionTemplate = "'申请预签名上传：' + #dto.fileName"
    )
    public PresignedUrlVO presignUpload(@Valid @RequestBody PresignUploadRequestDTO dto) {
        return generalResourceService.createPresignedUpload(dto);
    }

    /**
     * 获取 S3 预签名下载 URL（校验权限后签发短时下载链接）。
     *
     * @param codeDTO 资源业务编码参数
     * @return 预签名响应信息
     */
    @LoginOnly
    @PostMapping(value = "/presignDownload")
    @Operation(summary = "00-02-05 获取S3预签名下载URL")
    @OperationLog(
            operationType = OperationType.QUERY,
            spelKeys = {"dto=codeDTO"},
            descriptionTemplate = "'申请预签名下载：' + #dto.code"
    )
    public PresignedUrlVO presignDownload(@Valid @RequestBody UniversalCodeDTO codeDTO) {
        return generalResourceService.createPresignedDownload(codeDTO.getCode());
    }
}
