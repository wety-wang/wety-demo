package com.wety.demo.module.organization.controller;

import com.wety.demo.common.constant.GlobalConst;
import com.wety.demo.common.dto.UniversalCodeDTO;
import com.wety.demo.core.annotation.OperationLog;
import com.wety.demo.core.annotation.Permission;
import com.wety.demo.module.auditlog.constant.OperationType;
import com.wety.demo.module.auditlog.util.LogDescriptionBuilder;
import com.wety.demo.module.organization.dto.DeptAddDTO;
import com.wety.demo.module.organization.dto.DeptStatusUpdateDTO;
import com.wety.demo.module.organization.dto.DeptTreeQueryDTO;
import com.wety.demo.module.organization.dto.DeptUpdateDTO;
import com.wety.demo.module.organization.service.DeptService;
import com.wety.demo.module.organization.vo.DeptTreeVO;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 部门管理接口。
 */
@RestController
@RequestMapping(value = "/bac/org/dept")
@Tag(name = "101-01-00 组织架构-部门管理")
@Permission(code = "101-00-00", name = "组织架构", order = 101)
@Permission(code = "101-01-00", parentCode = "101-00-00", name = "部门管理", order = 1)
public class DeptController {

    @Resource
    private DeptService deptService;

    /**
     * 查询部门树。
     *
     * @param queryDTO 查询条件
     * @return 部门树列表
     */
    @PostMapping(value = "/tree")
    @Operation(summary = "查询部门树")
    @Permission(code = "101-01-01", parentCode = "101-01-00", name = "查看部门树", leafNode = GlobalConst.YES, order = 1)
    @OperationLog(
            operationType = OperationType.QUERY,
            spelKeys = {"dto=queryDTO"},
            descriptionTemplate = "'查询部门树'"
    )
    public List<DeptTreeVO> tree(@Valid @RequestBody(required = false) DeptTreeQueryDTO queryDTO) {
        return deptService.tree(queryDTO);
    }

    /**
     * 新增部门。
     *
     * @param addDTO 新增部门参数
     * @return 操作结果
     */
    @PostMapping(value = "/add")
    @Operation(summary = "新增部门")
    @Permission(code = "101-01-02", parentCode = "101-01-00", name = "新增部门", leafNode = GlobalConst.YES, order = 2)
    @OperationLog(
            operationType = OperationType.CREATE,
            spelKeys = {"dto=addDTO"},
            descriptionTemplate = "'新增部门：' + #dto.name"
    )
    public String add(@Valid @RequestBody DeptAddDTO addDTO) {
        deptService.add(addDTO);
        return GlobalConst.SUCCESS;
    }

    /**
     * 修改部门。
     *
     * @param updateDTO 修改部门参数
     * @return 操作结果
     */
    @PostMapping(value = "/update")
    @Operation(summary = "修改部门")
    @Permission(code = "101-01-03", parentCode = "101-01-00", name = "修改部门", leafNode = GlobalConst.YES, order = 3)
    @OperationLog(
            operationType = OperationType.UPDATE,
            spelKeys = {"dto=updateDTO"},
            descriptionTemplate = "'修改部门：' + #dto.code + ' -> ' + #dto.name"
    )
    public String update(@Valid @RequestBody DeptUpdateDTO updateDTO) {
        deptService.update(updateDTO);
        return GlobalConst.SUCCESS;
    }

    /**
     * 删除部门。
     *
     * @param codeDTO 部门编码参数
     * @return 操作结果
     */
    @PostMapping(value = "/delete")
    @Operation(summary = "删除部门")
    @Permission(code = "101-01-04", parentCode = "101-01-00", name = "删除部门", leafNode = GlobalConst.YES, order = 4)
    @OperationLog(
            operationType = OperationType.DELETE,
            spelKeys = {"dto=codeDTO"},
            beanClasses = {LogDescriptionBuilder.class},
            findMethodNames = {"desc=buildDeptDeleteDesc(#dto)"},
            descriptionTemplate = "#desc"
    )
    public String delete(@Valid @RequestBody UniversalCodeDTO codeDTO) {
        deptService.delete(codeDTO.getCode());
        return GlobalConst.SUCCESS;
    }

    /**
     * 启停部门。
     *
     * @param statusUpdateDTO 启停参数
     * @return 操作结果
     */
    @PostMapping(value = "/updateStatus")
    @Operation(summary = "启停部门")
    @Permission(code = "101-01-05", parentCode = "101-01-00", name = "启停部门", leafNode = GlobalConst.YES, order = 5)
    @OperationLog(
            operationType = OperationType.UPDATE,
            spelKeys = {"dto=statusUpdateDTO"},
            beanClasses = {LogDescriptionBuilder.class},
            findMethodNames = {"desc=buildDeptStatusDesc(#dto)"},
            descriptionTemplate = "#desc"
    )
    public String updateStatus(@Valid @RequestBody DeptStatusUpdateDTO statusUpdateDTO) {
        deptService.updateStatus(statusUpdateDTO);
        return GlobalConst.SUCCESS;
    }
}
