package com.wety.demo.module.notice.controller;

import com.wety.demo.common.constant.GlobalConst;
import com.wety.demo.common.dto.UniversalCodeDTO;
import com.wety.demo.core.annotation.OperationLog;
import com.wety.demo.core.annotation.Permission;
import com.wety.demo.core.annotation.RepeatSubmit;
import com.wety.demo.module.auditlog.constant.OperationType;
import com.wety.demo.module.notice.dto.SysNoticeAddDTO;
import com.wety.demo.module.notice.dto.SysNoticePageQueryDTO;
import com.wety.demo.module.notice.dto.SysNoticePublishDTO;
import com.wety.demo.module.notice.dto.SysNoticeUpdateDTO;
import com.wety.demo.module.notice.service.SysNoticeService;
import com.wety.demo.module.notice.vo.SysNoticeVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import com.wety.demo.common.response.PageResult;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 站内通知与公告管理端接口。
 */
@RestController
@RequestMapping(value = "/bac/system/notice")
@Tag(name = "103-05-00 系统管理-通知公告")
@Permission(code = "103-05-00", parentCode = "103-00-00", name = "通知公告", order = 5)
public class SysNoticeController {

    @Resource
    private SysNoticeService sysNoticeService;

    /**
     * 分页查询通知公告列表。
     *
     * @param queryDTO 查询条件
     * @return 通知公告分页结果
     */
    @PostMapping(value = "/listPageable")
    @Operation(summary = "分页查询通知公告")
    @Permission(code = "103-05-01", parentCode = "103-05-00", name = "查看通知列表", leafNode = GlobalConst.YES, order = 1)
    public PageResult<SysNoticeVO> listPageable(@Valid @RequestBody SysNoticePageQueryDTO queryDTO) {
        return sysNoticeService.listPageable(queryDTO);
    }

    /**
     * 新增通知公告。
     *
     * @param addDTO 新增参数
     * @return 操作结果
     */
    @PostMapping(value = "/add")
    @RepeatSubmit(intervalMillis = 3000L)
    @Operation(summary = "新增通知公告")
    @Permission(code = "103-05-02", parentCode = "103-05-00", name = "新增通知", leafNode = GlobalConst.YES, order = 2)
    @OperationLog(
            operationType = OperationType.CREATE,
            spelKeys = {"dto=addDTO"},
            descriptionTemplate = "'新增通知公告：' + #dto.title"
    )
    public String add(@Valid @RequestBody SysNoticeAddDTO addDTO) {
        sysNoticeService.add(addDTO);
        return GlobalConst.SUCCESS;
    }

    /**
     * 修改通知公告。
     *
     * @param updateDTO 修改参数
     * @return 操作结果
     */
    @PostMapping(value = "/update")
    @RepeatSubmit(intervalMillis = 3000L)
    @Operation(summary = "修改通知公告")
    @Permission(code = "103-05-03", parentCode = "103-05-00", name = "修改通知", leafNode = GlobalConst.YES, order = 3)
    @OperationLog(
            operationType = OperationType.UPDATE,
            spelKeys = {"dto=updateDTO"},
            descriptionTemplate = "'修改通知公告：' + #dto.title"
    )
    public String update(@Valid @RequestBody SysNoticeUpdateDTO updateDTO) {
        sysNoticeService.update(updateDTO);
        return GlobalConst.SUCCESS;
    }

    /**
     * 删除通知公告。
     *
     * @param codeDTO 通知业务编码
     * @return 操作结果
     */
    @PostMapping(value = "/delete")
    @RepeatSubmit(intervalMillis = 3000L)
    @Operation(summary = "删除通知公告")
    @Permission(code = "103-05-04", parentCode = "103-05-00", name = "删除通知", leafNode = GlobalConst.YES, order = 4)
    @OperationLog(
            operationType = OperationType.DELETE,
            spelKeys = {"dto=codeDTO"},
            descriptionTemplate = "'删除通知公告：' + #dto.code"
    )
    public String delete(@Valid @RequestBody UniversalCodeDTO codeDTO) {
        sysNoticeService.delete(codeDTO.getCode());
        return GlobalConst.SUCCESS;
    }

    /**
     * 发布或撤回通知公告。
     *
     * @param publishDTO 发布参数
     * @return 操作结果
     */
    @PostMapping(value = "/publish")
    @RepeatSubmit(intervalMillis = 3000L)
    @Operation(summary = "发布或撤回通知公告")
    @Permission(code = "103-05-05", parentCode = "103-05-00", name = "发布/撤回通知", leafNode = GlobalConst.YES, order = 5)
    @OperationLog(
            operationType = OperationType.UPDATE,
            spelKeys = {"dto=publishDTO"},
            descriptionTemplate = "'变更通知发布状态：' + #dto.code"
    )
    public String publish(@Valid @RequestBody SysNoticePublishDTO publishDTO) {
        sysNoticeService.publish(publishDTO);
        return GlobalConst.SUCCESS;
    }
}
