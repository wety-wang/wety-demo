package com.wety.demo.module.auditlog.controller;

import com.wety.demo.common.constant.GlobalConst;
import com.wety.demo.common.excel.ExcelUtils;
import com.wety.demo.core.annotation.OperationLog;
import com.wety.demo.core.annotation.Permission;
import com.wety.demo.core.annotation.RateLimit;
import com.wety.demo.module.auditlog.constant.OperationType;
import com.wety.demo.module.auditlog.dto.LoginLogPageQueryDTO;
import com.wety.demo.module.auditlog.service.LoginLogService;
import com.wety.demo.module.auditlog.util.LogDescriptionBuilder;
import com.wety.demo.module.auditlog.vo.LoginLogExportExcelVO;
import com.wety.demo.module.auditlog.vo.LoginLogInfoVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import com.wety.demo.common.response.PageResult;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 登录日志
 *
 * @author wety
 */
@RestController
@RequestMapping(value = "/bac/log/loginLog")
@Tag(name = "102-01-00 审计日志-登录日志")
@Permission(code = "102-00-00", name = "审计日志", order = 102)
@Permission(code = "102-01-00", parentCode = "102-00-00", name = "登录日志", order = 1)
public class LoginLogController {

    @Resource
    private LoginLogService loginLogService;

    /**
     * 登录日志列表查询
     */
    @OperationLog(
            spelKeys = {"dto=queryDTO"},
            beanClasses = {LogDescriptionBuilder.class},
            findMethodNames = {"desc=buildListPageableDesc(#dto)"},
            descriptionTemplate = "#desc"
    )
    @PostMapping(value = "/listPageable")
    @Operation(summary = "列表页")
    @Permission(code = "102-01-01", parentCode = "102-01-00", name = "查看列表", leafNode = GlobalConst.YES, order = 1)
    public PageResult<LoginLogInfoVO> listPageable(@Valid @RequestBody LoginLogPageQueryDTO queryDTO) {
        return loginLogService.listLoginLogPageable(queryDTO);
    }

    /**
     * 导出登录审计日志（二进制流下载）。
     *
     * @param response HTTP 响应
     * @param queryDTO 查询条件
     */
    @PostMapping(value = "/export")
    @RateLimit(count = 10, windowSeconds = 60, limitType = RateLimit.LimitType.USER)
    @Operation(summary = "导出登录日志")
    @Permission(code = "102-01-02", parentCode = "102-01-00", name = "导出登录日志", leafNode = GlobalConst.YES, order = 2)
    @OperationLog(
            operationType = OperationType.QUERY,
            descriptionTemplate = "'导出登录日志'"
    )
    public void export(HttpServletResponse response, @RequestBody(required = false) LoginLogPageQueryDTO queryDTO) {
        List<LoginLogExportExcelVO> rows = loginLogService.listExportLogs(queryDTO);
        ExcelUtils.exportExcel(response, "登录日志", "登录日志", LoginLogExportExcelVO.class, rows);
    }

}
