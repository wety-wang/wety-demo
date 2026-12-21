package com.wety.demo.module.organization.controller;

import com.wety.demo.common.constant.GlobalConst;
import com.wety.demo.common.dto.UniversalCodeDTO;
import com.wety.demo.common.excel.ExcelImportResultVO;
import com.wety.demo.common.excel.ExcelUtils;
import com.wety.demo.core.annotation.LoginOnly;
import com.wety.demo.core.annotation.OperationLog;
import com.wety.demo.core.annotation.Permission;
import com.wety.demo.core.annotation.RateLimit;
import com.wety.demo.core.annotation.RepeatSubmit;
import com.wety.demo.core.sensitive.SensitiveContext;
import com.wety.demo.module.auditlog.constant.OperationType;
import com.wety.demo.module.auditlog.util.LogDescriptionBuilder;
import com.wety.demo.module.organization.dto.OrgUserAddDTO;
import com.wety.demo.module.organization.dto.OrgUserImportExcelVO;
import com.wety.demo.module.organization.dto.OrgUserPageQueryDTO;
import com.wety.demo.module.organization.dto.OrgUserResetPasswordDTO;
import com.wety.demo.module.organization.dto.OrgUserStatusUpdateDTO;
import com.wety.demo.module.organization.dto.OrgUserUpdateDTO;
import com.wety.demo.module.organization.service.OrgUserService;
import com.wety.demo.module.organization.vo.OrgUserExportExcelVO;
import com.wety.demo.module.organization.vo.OrgUserInfoVO;
import com.wety.demo.module.user.service.PermissionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import com.wety.demo.common.response.PageResult;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * 组织架构用户管理接口。
 */
@RestController
@RequestMapping(value = "/bac/org/user")
@Tag(name = "101-03-00 组织架构-用户管理")
@Permission(code = "101-03-00", parentCode = "101-00-00", name = "用户管理", order = 3)
public class OrgUserController {

    @Resource
    private OrgUserService orgUserService;

    @Resource
    private PermissionService permissionService;

    /**
     * 分页查询用户。
     *
     * @param queryDTO 查询条件
     * @return 用户分页结果
     */
    @PostMapping(value = "/listPageable")
    @Operation(summary = "分页查询用户")
    @Permission(code = "101-03-01", parentCode = "101-03-00", name = "查看列表", leafNode = GlobalConst.YES, dependencyCodes = {"101-01-01"}, order = 1)
    @OperationLog(
            operationType = OperationType.QUERY,
            spelKeys = {"dto=queryDTO"},
            descriptionTemplate = "'查看用户列表'"
    )
    public PageResult<OrgUserInfoVO> listPageable(@Valid @RequestBody OrgUserPageQueryDTO queryDTO) {
        return orgUserService.listPageable(queryDTO);
    }

    /**
     * 查询用户详情（登录即可访问，服务层执行数据权限防越权校验）。
     *
     * @param codeDTO 用户编码参数
     * @return 用户详情
     */
    @LoginOnly
    @PostMapping(value = "/query")
    @Operation(summary = "查询用户详情")
    public OrgUserInfoVO query(@Valid @RequestBody UniversalCodeDTO codeDTO) {
        if (permissionService != null && permissionService.listAccountPermission().contains("101-03-03")) {
            // 仅具备用户编辑权限的操作人查询编辑详情时跳过脱敏，避免编辑回写掩码
            SensitiveContext.setSkipMasking(true);
        }
        return orgUserService.query(codeDTO.getCode());
    }

    /**
     * 新增用户。
     *
     * @param addDTO 新增用户参数
     * @return 操作结果
     */
    @PostMapping(value = "/add")
    @Operation(summary = "新增用户")
    @Permission(code = "101-03-02", parentCode = "101-03-00", name = "新增用户", leafNode = GlobalConst.YES, dependencyCodes = {"101-01-01"}, order = 2)
    @OperationLog(
            operationType = OperationType.CREATE,
            spelKeys = {"dto=addDTO"},
            descriptionTemplate = "'新增用户：' + #dto.loginName"
    )
    public String add(@Valid @RequestBody OrgUserAddDTO addDTO) {
        orgUserService.add(addDTO);
        return GlobalConst.SUCCESS;
    }

    /**
     * 修改用户。
     *
     * @param updateDTO 修改用户参数
     * @return 操作结果
     */
    @PostMapping(value = "/update")
    @Operation(summary = "修改用户")
    @Permission(code = "101-03-03", parentCode = "101-03-00", name = "修改用户", leafNode = GlobalConst.YES, dependencyCodes = {"101-01-01"}, order = 3)
    @OperationLog(
            operationType = OperationType.UPDATE,
            spelKeys = {"dto=updateDTO"},
            descriptionTemplate = "'修改用户：' + #dto.code"
    )
    public String update(@Valid @RequestBody OrgUserUpdateDTO updateDTO) {
        orgUserService.update(updateDTO);
        return GlobalConst.SUCCESS;
    }

    /**
     * 删除用户。
     *
     * @param codeDTO 用户编码参数
     * @return 操作结果
     */
    @PostMapping(value = "/delete")
    @Operation(summary = "删除用户")
    @Permission(code = "101-03-04", parentCode = "101-03-00", name = "删除用户", leafNode = GlobalConst.YES, order = 4)
    @OperationLog(
            operationType = OperationType.DELETE,
            spelKeys = {"dto=codeDTO"},
            beanClasses = {LogDescriptionBuilder.class},
            findMethodNames = {"desc=buildOrgUserDeleteDesc(#dto)"},
            descriptionTemplate = "#desc"
    )
    public String delete(@Valid @RequestBody UniversalCodeDTO codeDTO) {
        orgUserService.delete(codeDTO.getCode());
        return GlobalConst.SUCCESS;
    }

    /**
     * 启停用户。
     *
     * @param statusUpdateDTO 启停参数
     * @return 操作结果
     */
    @PostMapping(value = "/updateStatus")
    @Operation(summary = "启停用户")
    @Permission(code = "101-03-05", parentCode = "101-03-00", name = "启停用户", leafNode = GlobalConst.YES, order = 5)
    @OperationLog(
            operationType = OperationType.UPDATE,
            spelKeys = {"dto=statusUpdateDTO"},
            beanClasses = {LogDescriptionBuilder.class},
            findMethodNames = {"desc=buildOrgUserStatusDesc(#dto)"},
            descriptionTemplate = "#desc"
    )
    public String updateStatus(@Valid @RequestBody OrgUserStatusUpdateDTO statusUpdateDTO) {
        orgUserService.updateStatus(statusUpdateDTO);
        return GlobalConst.SUCCESS;
    }

    /**
     * 重置用户密码。
     *
     * @param resetDTO 重置密码参数
     * @return 操作结果
     */
    @PostMapping(value = "/resetPassword")
    @Operation(summary = "重置用户密码")
    @Permission(code = "101-03-06", parentCode = "101-03-00", name = "重置密码", leafNode = GlobalConst.YES, order = 6)
    @OperationLog(
            operationType = OperationType.UPDATE,
            spelKeys = {"dto=resetDTO"},
            beanClasses = {LogDescriptionBuilder.class},
            findMethodNames = {"desc=buildOrgUserResetPasswordDesc(#dto)"},
            descriptionTemplate = "#desc"
    )
    public String resetPassword(@Valid @RequestBody OrgUserResetPasswordDTO resetDTO) {
        orgUserService.resetPassword(resetDTO);
        return GlobalConst.SUCCESS;
    }

    /**
     * 导出用户列表为 Excel 文件（二进制流下载）。
     *
     * @param response HTTP 响应
     * @param queryDTO 查询条件
     */
    @PostMapping(value = "/export")
    @RateLimit(count = 10, windowSeconds = 60, limitType = RateLimit.LimitType.USER)
    @Operation(summary = "导出用户 Excel")
    @Permission(code = "101-03-07", parentCode = "101-03-00", name = "导出用户", leafNode = GlobalConst.YES, order = 7)
    @OperationLog(
            operationType = OperationType.QUERY,
            descriptionTemplate = "'导出用户列表'"
    )
    public void export(HttpServletResponse response, @RequestBody(required = false) OrgUserPageQueryDTO queryDTO) {
        List<OrgUserExportExcelVO> rows = orgUserService.listExportUsers(queryDTO);
        ExcelUtils.exportExcel(response, "用户列表", "用户列表", OrgUserExportExcelVO.class, rows);
    }

    /**
     * 下载用户导入 Excel 模板（二进制流下载）。
     *
     * @param response HTTP 响应
     */
    @PostMapping(value = "/importTemplate")
    @Operation(summary = "下载用户导入模板")
    @Permission(code = "101-03-02", parentCode = "101-03-00", name = "新增用户", leafNode = GlobalConst.YES, dependencyCodes = {"101-01-01"}, order = 2)
    public void importTemplate(HttpServletResponse response) {
        OrgUserImportExcelVO sample = new OrgUserImportExcelVO();
        sample.setLoginName("zhangsan");
        sample.setUserName("张三");
        sample.setPassword("123456");
        sample.setPrimaryDeptCode("dept-root");
        sample.setPhoneNumber("13800138000");
        sample.setEmail("zhangsan@example.com");
        sample.setStatusLabel("正常");
        ExcelUtils.exportExcel(
                response,
                "用户导入模板",
                "用户导入",
                OrgUserImportExcelVO.class,
                List.of(sample),
                orgUserService.buildImportTemplateDropdowns()
        );
    }

    /**
     * 批量导入用户 Excel 数据。
     *
     * @param file 上传的 Excel 文件
     * @return 导入汇总结果
     */
    @PostMapping(value = "/importData")
    @RepeatSubmit(intervalMillis = 3000L)
    @RateLimit(count = 10, windowSeconds = 60, limitType = RateLimit.LimitType.USER)
    @Operation(summary = "批量导入用户")
    @Permission(code = "101-03-02", parentCode = "101-03-00", name = "新增用户", leafNode = GlobalConst.YES, dependencyCodes = {"101-01-01"}, order = 2)
    @OperationLog(
            operationType = OperationType.CREATE,
            descriptionTemplate = "'批量导入用户'"
    )
    public ExcelImportResultVO importData(@RequestPart("file") MultipartFile file) {
        List<OrgUserImportExcelVO> rows = ExcelUtils.readExcel(
                file, OrgUserImportExcelVO.class, ExcelUtils.DEFAULT_MAX_IMPORT_ROWS);
        return orgUserService.importUsers(rows);
    }
}
