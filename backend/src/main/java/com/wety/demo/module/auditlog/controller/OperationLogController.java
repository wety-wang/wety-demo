package com.wety.demo.module.auditlog.controller;

import com.wety.demo.common.constant.GlobalConst;
import com.wety.demo.common.dto.CodeNameDTO;
import com.wety.demo.common.excel.ExcelUtils;
import com.wety.demo.core.annotation.LoginOnly;
import com.wety.demo.core.annotation.OperationLog;
import com.wety.demo.core.annotation.Permission;
import com.wety.demo.core.annotation.PermissionHolder;
import com.wety.demo.core.annotation.RateLimit;
import com.wety.demo.core.authorization.PermissionCache;
import com.wety.demo.module.auditlog.constant.OperationType;
import com.wety.demo.module.auditlog.dto.OperationLogPageQueryDTO;
import com.wety.demo.module.auditlog.service.OperationLogService;
import com.wety.demo.module.auditlog.util.LogDescriptionBuilder;
import com.wety.demo.module.auditlog.vo.OperationLogExportExcelVO;
import com.wety.demo.module.auditlog.vo.OperationLogInfoVO;
import com.wety.demo.module.user.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import com.wety.demo.common.response.PageResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;

/**
 * 操作日志
 *
 * @author wety
 */
@RestController
@RequestMapping(value = "/bac/log/operationLog")
@Tag(name = "102-02-00 审计日志-操作日志")
@Permission(code = "102-02-00", parentCode = "102-00-00", name = "操作日志", order = 2)
public class OperationLogController {

    @Resource
    private OperationLogService operationLogService;
    @Autowired
    private UserService userService;

    /**
     * 操作日志列表查询
     */
    @OperationLog(
            spelKeys = {"dto=queryDTO"},
            beanClasses = {LogDescriptionBuilder.class},
            findMethodNames = {"desc=buildOperationListPageableDesc(#dto)"},
            descriptionTemplate = "#desc"
    )
    @PostMapping(value = "/listPageable")
    @Operation(summary = "列表页")
    @Permission(code = "102-02-01", parentCode = "102-02-00", name = "查看列表", leafNode = GlobalConst.YES, order = 1)
    public PageResult<OperationLogInfoVO> listPageable(@Valid @RequestBody OperationLogPageQueryDTO queryDTO) {
        return operationLogService.listOperationLogPageable(queryDTO);
    }

    /**
     * 导出操作审计日志（二进制流下载）。
     *
     * @param response HTTP 响应
     * @param queryDTO 查询条件
     */
    @PostMapping(value = "/export")
    @RateLimit(count = 10, windowSeconds = 60, limitType = RateLimit.LimitType.USER)
    @Operation(summary = "导出操作日志")
    @Permission(code = "102-02-02", parentCode = "102-02-00", name = "导出操作日志", leafNode = GlobalConst.YES, order = 2)
    @OperationLog(
            operationType = OperationType.QUERY,
            descriptionTemplate = "'导出操作日志'"
    )
    public void export(HttpServletResponse response, @RequestBody(required = false) OperationLogPageQueryDTO queryDTO) {
        List<OperationLogExportExcelVO> rows = operationLogService.listExportLogs(queryDTO);
        ExcelUtils.exportExcel(response, "操作日志", "操作日志", OperationLogExportExcelVO.class, rows);
    }

    /**
     * 用户列表查询
     */
    @LoginOnly
    @GetMapping(value = "/listAllUser")
    @Operation(summary = "用户列表")
    public List<CodeNameDTO> listAllUser() {
        return userService.listAll();
    }

    /**
     * 模块树查询：返回分层的权限（模块）树
     */
    @LoginOnly
    @GetMapping(value = "/queryModuleTree")
    @Operation(summary = "模块树")
    public List<PermissionHolder> queryModuleTree() {
        // 获取完整的权限树（包含方法级叶子权限）
        List<PermissionHolder> fullTree = PermissionCache.getPermissionHierarchicalList();
        // 仅返回模块（非叶子）节点，递归构造新节点副本并移除所有叶子权限
        List<PermissionHolder> modules = new ArrayList<>();
        if (fullTree != null) {
            for (PermissionHolder root : fullTree) {
                PermissionHolder filtered = filterNonLeafRecursively(root);
                if (filtered != null) {
                    modules.add(filtered);
                }
            }
        }
        return modules;
    }

    /**
     * 递归过滤节点：仅保留非叶子权限（模块），创建新节点副本以隔离原缓存对象。
     *
     * @param node 原始节点
     * @return 新的非叶子节点副本，如果是叶子则返回 null
     */
    private PermissionHolder filterNonLeafRecursively(PermissionHolder node) {
        if (node == null || GlobalConst.YES.equals(node.getLeafNode())) {
            return null;
        }
        // 创建新副本，禁止修改传入节点的 children 列表
        PermissionHolder copy = node.copyWithoutChildren();
        List<PermissionHolder> children = node.getChildren();
        if (children != null && !children.isEmpty()) {
            List<PermissionHolder> filteredChildren = new ArrayList<>();
            for (PermissionHolder child : children) {
                PermissionHolder filteredChild = filterNonLeafRecursively(child);
                if (filteredChild != null) {
                    filteredChildren.add(filteredChild);
                }
            }
            copy.setChildren(filteredChildren.isEmpty() ? null : filteredChildren);
        } else {
            copy.setChildren(null);
        }
        return copy;
    }

}
