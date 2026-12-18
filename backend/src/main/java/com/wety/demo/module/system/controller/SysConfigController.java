package com.wety.demo.module.system.controller;

import com.wety.demo.common.constant.GlobalConst;
import com.wety.demo.common.dto.UniversalCodeDTO;
import com.wety.demo.core.annotation.LoginOnly;
import com.wety.demo.core.annotation.OperationLog;
import com.wety.demo.core.annotation.Permission;
import com.wety.demo.module.auditlog.constant.OperationType;
import com.wety.demo.module.auditlog.util.LogDescriptionBuilder;
import com.wety.demo.module.system.dto.SysConfigAddDTO;
import com.wety.demo.module.system.dto.SysConfigKeyQueryDTO;
import com.wety.demo.module.system.dto.SysConfigPageQueryDTO;
import com.wety.demo.module.system.dto.SysConfigUpdateDTO;
import com.wety.demo.module.system.service.SysConfigService;
import com.wety.demo.module.system.vo.SysConfigVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import com.wety.demo.common.response.PageResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 系统参数配置管理接口。
 */
@RestController
@RequestMapping(value = "/bac/system/config")
@Tag(name = "103-02-00 系统管理-系统参数")
@Permission(code = "103-02-00", parentCode = "103-00-00", name = "系统参数", order = 2)
public class SysConfigController {

    @Resource
    private SysConfigService sysConfigService;

    /**
     * 分页查询系统参数。
     *
     * @param queryDTO 查询参数
     * @return 系统参数分页结果
     */
    @PostMapping(value = "/listPageable")
    @Operation(summary = "分页查询系统参数")
    @Permission(code = "103-02-01", parentCode = "103-02-00", name = "查看系统参数", leafNode = GlobalConst.YES, order = 1)
    @OperationLog(
            operationType = OperationType.QUERY,
            spelKeys = {"dto=queryDTO"},
            descriptionTemplate = "'查看系统参数列表'"
    )
    public PageResult<SysConfigVO> listPageable(@Valid @RequestBody SysConfigPageQueryDTO queryDTO) {
        return sysConfigService.listPageable(queryDTO);
    }

    /**
     * 新增系统参数。
     *
     * @param addDTO 新增参数请求
     * @return 操作结果
     */
    @PostMapping(value = "/add")
    @Operation(summary = "新增系统参数")
    @Permission(code = "103-02-02", parentCode = "103-02-00", name = "新增系统参数", leafNode = GlobalConst.YES, order = 2)
    @OperationLog(
            operationType = OperationType.CREATE,
            spelKeys = {"dto=addDTO"},
            descriptionTemplate = "'新增系统参数：' + #dto.configKey"
    )
    public String add(@Valid @RequestBody SysConfigAddDTO addDTO) {
        sysConfigService.add(addDTO);
        return GlobalConst.SUCCESS;
    }

    /**
     * 修改系统参数。
     *
     * @param updateDTO 修改参数请求
     * @return 操作结果
     */
    @PostMapping(value = "/update")
    @Operation(summary = "修改系统参数")
    @Permission(code = "103-02-03", parentCode = "103-02-00", name = "修改系统参数", leafNode = GlobalConst.YES, order = 3)
    @OperationLog(
            operationType = OperationType.UPDATE,
            spelKeys = {"dto=updateDTO"},
            descriptionTemplate = "'修改系统参数：' + #dto.configKey"
    )
    public String update(@Valid @RequestBody SysConfigUpdateDTO updateDTO) {
        sysConfigService.update(updateDTO);
        return GlobalConst.SUCCESS;
    }

    /**
     * 删除系统参数。
     *
     * @param codeDTO 参数业务编码
     * @return 操作结果
     */
    @PostMapping(value = "/delete")
    @Operation(summary = "删除系统参数")
    @Permission(code = "103-02-04", parentCode = "103-02-00", name = "删除系统参数", leafNode = GlobalConst.YES, order = 4)
    @OperationLog(
            operationType = OperationType.DELETE,
            spelKeys = {"dto=codeDTO"},
            beanClasses = {LogDescriptionBuilder.class},
            findMethodNames = {"desc=buildSysConfigDeleteDesc(#dto)"},
            descriptionTemplate = "#desc"
    )
    public String delete(@Valid @RequestBody UniversalCodeDTO codeDTO) {
        sysConfigService.delete(codeDTO.getCode());
        return GlobalConst.SUCCESS;
    }

    /**
     * 按参数键名获取系统参数（登录即可访问）。
     *
     * @param queryDTO 参数键名查询参数
     * @return 系统参数信息
     */
    @LoginOnly
    @GetMapping(value = "/getByKey")
    @Operation(summary = "按参数键名获取系统参数")
    public SysConfigVO getByKey(@Valid @ModelAttribute SysConfigKeyQueryDTO queryDTO) {
        return sysConfigService.getByKey(queryDTO.getConfigKey().trim());
    }
}
