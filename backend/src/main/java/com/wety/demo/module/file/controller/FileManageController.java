package com.wety.demo.module.file.controller;

import com.wety.demo.common.constant.GlobalConst;
import com.wety.demo.common.dto.UniversalCodeDTO;
import com.wety.demo.core.annotation.OperationLog;
import com.wety.demo.core.annotation.Permission;
import com.wety.demo.core.annotation.RepeatSubmit;
import com.wety.demo.module.auditlog.constant.OperationType;
import com.wety.demo.module.file.dto.GeneralResourcePageQueryDTO;
import com.wety.demo.module.file.service.GeneralResourceService;
import com.wety.demo.module.file.vo.GeneralResourceVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import com.wety.demo.common.response.PageResult;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * 系统文件资源管理接口。
 */
@RestController
@RequestMapping(value = "/bac/system/file")
@Tag(name = "103-04-00 系统管理-文件管理")
@Permission(code = "103-04-00", parentCode = "103-00-00", name = "文件管理", order = 4)
public class FileManageController {

    @Resource
    private GeneralResourceService generalResourceService;

    /**
     * 分页查询文件资源。
     *
     * @param queryDTO 查询条件
     * @return 文件资源分页列表
     */
    @PostMapping(value = "/listPageable")
    @Operation(summary = "分页查询文件资源")
    @Permission(code = "103-04-01", parentCode = "103-04-00", name = "查看文件列表", leafNode = GlobalConst.YES, order = 1)
    public PageResult<GeneralResourceVO> listPageable(@Valid @RequestBody GeneralResourcePageQueryDTO queryDTO) {
        return generalResourceService.listPageable(queryDTO);
    }

    /**
     * 删除指定文件资源。
     *
     * @param codeDTO 资源业务编码参数
     * @return 操作结果
     */
    @PostMapping(value = "/delete")
    @RepeatSubmit(intervalMillis = 3000L)
    @Operation(summary = "删除文件资源")
    @Permission(code = "103-04-02", parentCode = "103-04-00", name = "删除文件", leafNode = GlobalConst.YES, order = 2)
    @OperationLog(
            operationType = OperationType.DELETE,
            spelKeys = {"dto=codeDTO"},
            descriptionTemplate = "'删除文件资源：' + #dto.code"
    )
    public String delete(@Valid @RequestBody UniversalCodeDTO codeDTO) {
        generalResourceService.deleteResource(codeDTO.getCode());
        return GlobalConst.SUCCESS;
    }

    /**
     * 文件管理专用上传接口（受菜单按钮权限控制）。
     *
     * @param file 上传文件
     * @return 资源信息 VO
     */
    @PostMapping(value = "/upload")
    @Operation(summary = "文件管理上传文件")
    @Permission(code = "103-04-03", parentCode = "103-04-00", name = "上传文件", leafNode = GlobalConst.YES, order = 3)
    @OperationLog(
            operationType = OperationType.CREATE,
            descriptionTemplate = "'文件管理上传文件'"
    )
    public GeneralResourceVO upload(@RequestPart("file") MultipartFile file) {
        return generalResourceService.upload(file);
    }
}
