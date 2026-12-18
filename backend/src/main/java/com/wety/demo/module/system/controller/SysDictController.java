package com.wety.demo.module.system.controller;

import com.wety.demo.common.constant.GlobalConst;
import com.wety.demo.common.dto.UniversalCodeDTO;
import com.wety.demo.core.annotation.LoginOnly;
import com.wety.demo.core.annotation.OperationLog;
import com.wety.demo.core.annotation.Permission;
import com.wety.demo.module.auditlog.constant.OperationType;
import com.wety.demo.module.auditlog.util.LogDescriptionBuilder;
import com.wety.demo.module.system.dto.DictItemByTypeQueryDTO;
import com.wety.demo.module.system.dto.SysDictItemAddDTO;
import com.wety.demo.module.system.dto.SysDictItemPageQueryDTO;
import com.wety.demo.module.system.dto.SysDictItemUpdateDTO;
import com.wety.demo.module.system.dto.SysDictTypeAddDTO;
import com.wety.demo.module.system.dto.SysDictTypePageQueryDTO;
import com.wety.demo.module.system.dto.SysDictTypeUpdateDTO;
import com.wety.demo.module.system.service.SysDictService;
import com.wety.demo.module.system.vo.SysDictItemVO;
import com.wety.demo.module.system.vo.SysDictTypeVO;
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

import java.util.List;

/**
 * 数据字典管理接口。
 */
@RestController
@RequestMapping(value = "/bac/system/dict")
@Tag(name = "103-01-00 系统管理-数据字典")
@Permission(code = "103-00-00", name = "系统管理", order = 103)
@Permission(code = "103-01-00", parentCode = "103-00-00", name = "数据字典", order = 1)
public class SysDictController {

    @Resource
    private SysDictService sysDictService;

    /**
     * 分页查询数据字典类型。
     *
     * @param queryDTO 查询参数
     * @return 字典类型分页结果
     */
    @PostMapping(value = "/type/listPageable")
    @Operation(summary = "分页查询数据字典类型")
    @Permission(code = "103-01-01", parentCode = "103-01-00", name = "查看字典类型", leafNode = GlobalConst.YES, order = 1)
    @OperationLog(
            operationType = OperationType.QUERY,
            spelKeys = {"dto=queryDTO"},
            descriptionTemplate = "'查看字典类型列表'"
    )
    public PageResult<SysDictTypeVO> listTypePageable(@Valid @RequestBody SysDictTypePageQueryDTO queryDTO) {
        return sysDictService.listTypePageable(queryDTO);
    }

    /**
     * 新增数据字典类型。
     *
     * @param addDTO 新增字典类型参数
     * @return 操作结果
     */
    @PostMapping(value = "/type/add")
    @Operation(summary = "新增数据字典类型")
    @Permission(code = "103-01-02", parentCode = "103-01-00", name = "新增字典类型", leafNode = GlobalConst.YES, order = 2)
    @OperationLog(
            operationType = OperationType.CREATE,
            spelKeys = {"dto=addDTO"},
            descriptionTemplate = "'新增字典类型：' + #dto.dictName + '(' + #dto.dictType + ')'"
    )
    public String addType(@Valid @RequestBody SysDictTypeAddDTO addDTO) {
        sysDictService.addType(addDTO);
        return GlobalConst.SUCCESS;
    }

    /**
     * 修改数据字典类型。
     *
     * @param updateDTO 修改字典类型参数
     * @return 操作结果
     */
    @PostMapping(value = "/type/update")
    @Operation(summary = "修改数据字典类型")
    @Permission(code = "103-01-03", parentCode = "103-01-00", name = "修改字典类型", leafNode = GlobalConst.YES, order = 3)
    @OperationLog(
            operationType = OperationType.UPDATE,
            spelKeys = {"dto=updateDTO"},
            descriptionTemplate = "'修改字典类型：' + #dto.code + ' -> ' + #dto.dictType"
    )
    public String updateType(@Valid @RequestBody SysDictTypeUpdateDTO updateDTO) {
        sysDictService.updateType(updateDTO);
        return GlobalConst.SUCCESS;
    }

    /**
     * 删除数据字典类型。
     *
     * @param codeDTO 字典类型业务编码
     * @return 操作结果
     */
    @PostMapping(value = "/type/delete")
    @Operation(summary = "删除数据字典类型")
    @Permission(code = "103-01-04", parentCode = "103-01-00", name = "删除字典类型", leafNode = GlobalConst.YES, order = 4)
    @OperationLog(
            operationType = OperationType.DELETE,
            spelKeys = {"dto=codeDTO"},
            beanClasses = {LogDescriptionBuilder.class},
            findMethodNames = {"desc=buildDictTypeDeleteDesc(#dto)"},
            descriptionTemplate = "#desc"
    )
    public String deleteType(@Valid @RequestBody UniversalCodeDTO codeDTO) {
        sysDictService.deleteType(codeDTO.getCode());
        return GlobalConst.SUCCESS;
    }

    /**
     * 分页查询数据字典项。
     *
     * @param queryDTO 查询参数
     * @return 字典项分页结果
     */
    @PostMapping(value = "/item/listPageable")
    @Operation(summary = "分页查询数据字典项")
    @Permission(code = "103-01-05", parentCode = "103-01-00", name = "查看字典项", leafNode = GlobalConst.YES, order = 5)
    @OperationLog(
            operationType = OperationType.QUERY,
            spelKeys = {"dto=queryDTO"},
            descriptionTemplate = "'查看字典项列表'"
    )
    public PageResult<SysDictItemVO> listItemPageable(@Valid @RequestBody SysDictItemPageQueryDTO queryDTO) {
        return sysDictService.listItemPageable(queryDTO);
    }

    /**
     * 新增数据字典项。
     *
     * @param addDTO 新增字典项参数
     * @return 操作结果
     */
    @PostMapping(value = "/item/add")
    @Operation(summary = "新增数据字典项")
    @Permission(code = "103-01-06", parentCode = "103-01-00", name = "新增字典项", leafNode = GlobalConst.YES, order = 6)
    @OperationLog(
            operationType = OperationType.CREATE,
            spelKeys = {"dto=addDTO"},
            descriptionTemplate = "'新增字典项：' + #dto.dictType + ' -> ' + #dto.itemLabel"
    )
    public String addItem(@Valid @RequestBody SysDictItemAddDTO addDTO) {
        sysDictService.addItem(addDTO);
        return GlobalConst.SUCCESS;
    }

    /**
     * 修改数据字典项。
     *
     * @param updateDTO 修改字典项参数
     * @return 操作结果
     */
    @PostMapping(value = "/item/update")
    @Operation(summary = "修改数据字典项")
    @Permission(code = "103-01-07", parentCode = "103-01-00", name = "修改字典项", leafNode = GlobalConst.YES, order = 7)
    @OperationLog(
            operationType = OperationType.UPDATE,
            spelKeys = {"dto=updateDTO"},
            descriptionTemplate = "'修改字典项：' + #dto.code + ' -> ' + #dto.itemLabel"
    )
    public String updateItem(@Valid @RequestBody SysDictItemUpdateDTO updateDTO) {
        sysDictService.updateItem(updateDTO);
        return GlobalConst.SUCCESS;
    }

    /**
     * 删除数据字典项。
     *
     * @param codeDTO 字典项业务编码
     * @return 操作结果
     */
    @PostMapping(value = "/item/delete")
    @Operation(summary = "删除数据字典项")
    @Permission(code = "103-01-08", parentCode = "103-01-00", name = "删除字典项", leafNode = GlobalConst.YES, order = 8)
    @OperationLog(
            operationType = OperationType.DELETE,
            spelKeys = {"dto=codeDTO"},
            beanClasses = {LogDescriptionBuilder.class},
            findMethodNames = {"desc=buildDictItemDeleteDesc(#dto)"},
            descriptionTemplate = "#desc"
    )
    public String deleteItem(@Valid @RequestBody UniversalCodeDTO codeDTO) {
        sysDictService.deleteItem(codeDTO.getCode());
        return GlobalConst.SUCCESS;
    }

    /**
     * 按字典类型查询启用的字典项列表（登录即可访问）。
     *
     * @param queryDTO 字典类型查询参数
     * @return 启用字典项列表
     */
    @LoginOnly
    @GetMapping(value = "/item/listByType")
    @Operation(summary = "按字典类型查询启用的字典项")
    public List<SysDictItemVO> listByType(@Valid @ModelAttribute DictItemByTypeQueryDTO queryDTO) {
        return sysDictService.listByType(queryDTO.getDictType().trim());
    }
}
