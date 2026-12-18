package com.wety.demo.module.job.controller;

import com.wety.demo.common.constant.GlobalConst;
import com.wety.demo.common.dto.UniversalCodeDTO;
import com.wety.demo.core.annotation.OperationLog;
import com.wety.demo.core.annotation.Permission;
import com.wety.demo.core.annotation.RateLimit;
import com.wety.demo.core.annotation.RepeatSubmit;
import com.wety.demo.module.auditlog.constant.OperationType;
import com.wety.demo.module.job.dto.SysJobAddDTO;
import com.wety.demo.module.job.dto.SysJobLogPageQueryDTO;
import com.wety.demo.module.job.dto.SysJobPageQueryDTO;
import com.wety.demo.module.job.dto.SysJobStatusUpdateDTO;
import com.wety.demo.module.job.dto.SysJobUpdateDTO;
import com.wety.demo.module.job.service.SysJobService;
import com.wety.demo.module.job.vo.JobHandlerOptionVO;
import com.wety.demo.module.job.vo.SysJobLogVO;
import com.wety.demo.module.job.vo.SysJobVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import com.wety.demo.common.response.PageResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 定时任务管理与调度控制接口。
 */
@RestController
@RequestMapping(value = "/bac/system/job")
@Tag(name = "103-06-00 系统管理-定时任务")
@Permission(code = "103-06-00", parentCode = "103-00-00", name = "定时任务", order = 6)
public class SysJobController {

    @Resource
    private SysJobService sysJobService;

    /**
     * 分页查询定时任务。
     *
     * @param queryDTO 查询条件
     * @return 任务分页列表
     */
    @PostMapping(value = "/listPageable")
    @Operation(summary = "分页查询定时任务")
    @Permission(code = "103-06-01", parentCode = "103-06-00", name = "查看定时任务", leafNode = GlobalConst.YES, order = 1)
    public PageResult<SysJobVO> listPageable(@Valid @RequestBody SysJobPageQueryDTO queryDTO) {
        return sysJobService.listPageable(queryDTO);
    }

    /**
     * 查询所有白名单定时任务处理器。
     *
     * @return 处理器选项列表
     */
    @GetMapping(value = "/handlers")
    @Operation(summary = "查询白名单任务处理器")
    @Permission(code = "103-06-01", parentCode = "103-06-00", name = "查看定时任务", leafNode = GlobalConst.YES, order = 1)
    public List<JobHandlerOptionVO> handlers() {
        return sysJobService.listHandlers();
    }

    /**
     * 新增定时任务。
     *
     * @param addDTO 新增参数
     * @return 操作结果
     */
    @PostMapping(value = "/add")
    @RepeatSubmit(intervalMillis = 3000L)
    @Operation(summary = "新增定时任务")
    @Permission(code = "103-06-02", parentCode = "103-06-00", name = "新增定时任务", leafNode = GlobalConst.YES, order = 2)
    @OperationLog(
            operationType = OperationType.CREATE,
            spelKeys = {"dto=addDTO"},
            descriptionTemplate = "'新增定时任务：' + #dto.jobName"
    )
    public String add(@Valid @RequestBody SysJobAddDTO addDTO) {
        sysJobService.add(addDTO);
        return GlobalConst.SUCCESS;
    }

    /**
     * 修改定时任务。
     *
     * @param updateDTO 修改参数
     * @return 操作结果
     */
    @PostMapping(value = "/update")
    @RepeatSubmit(intervalMillis = 3000L)
    @Operation(summary = "修改定时任务")
    @Permission(code = "103-06-03", parentCode = "103-06-00", name = "修改定时任务", leafNode = GlobalConst.YES, order = 3)
    @OperationLog(
            operationType = OperationType.UPDATE,
            spelKeys = {"dto=updateDTO"},
            descriptionTemplate = "'修改定时任务：' + #dto.jobName"
    )
    public String update(@Valid @RequestBody SysJobUpdateDTO updateDTO) {
        sysJobService.update(updateDTO);
        return GlobalConst.SUCCESS;
    }

    /**
     * 删除定时任务。
     *
     * @param codeDTO 任务编码参数
     * @return 操作结果
     */
    @PostMapping(value = "/delete")
    @RepeatSubmit(intervalMillis = 3000L)
    @Operation(summary = "删除定时任务")
    @Permission(code = "103-06-04", parentCode = "103-06-00", name = "删除定时任务", leafNode = GlobalConst.YES, order = 4)
    @OperationLog(
            operationType = OperationType.DELETE,
            spelKeys = {"dto=codeDTO"},
            descriptionTemplate = "'删除定时任务：' + #dto.code"
    )
    public String delete(@Valid @RequestBody UniversalCodeDTO codeDTO) {
        sysJobService.delete(codeDTO.getCode());
        return GlobalConst.SUCCESS;
    }

    /**
     * 启停定时任务。
     *
     * @param statusUpdateDTO 启停参数
     * @return 操作结果
     */
    @PostMapping(value = "/updateStatus")
    @RepeatSubmit(intervalMillis = 3000L)
    @Operation(summary = "启停定时任务")
    @Permission(code = "103-06-05", parentCode = "103-06-00", name = "启停/执行定时任务", leafNode = GlobalConst.YES, order = 5)
    @OperationLog(
            operationType = OperationType.UPDATE,
            spelKeys = {"dto=statusUpdateDTO"},
            descriptionTemplate = "'变更定时任务状态：' + #dto.code"
    )
    public String updateStatus(@Valid @RequestBody SysJobStatusUpdateDTO statusUpdateDTO) {
        sysJobService.updateStatus(statusUpdateDTO);
        return GlobalConst.SUCCESS;
    }

    /**
     * 立即执行一次定时任务。
     *
     * @param codeDTO 任务编码参数
     * @return 操作结果
     */
    @PostMapping(value = "/runOnce")
    @RateLimit(count = 20, windowSeconds = 60, limitType = RateLimit.LimitType.USER)
    @Operation(summary = "立即执行一次定时任务")
    @Permission(code = "103-06-05", parentCode = "103-06-00", name = "启停/执行定时任务", leafNode = GlobalConst.YES, order = 5)
    @OperationLog(
            operationType = OperationType.UPDATE,
            spelKeys = {"dto=codeDTO"},
            descriptionTemplate = "'手动触发定时任务：' + #dto.code"
    )
    public String runOnce(@Valid @RequestBody UniversalCodeDTO codeDTO) {
        sysJobService.runOnce(codeDTO.getCode());
        return GlobalConst.SUCCESS;
    }

    /**
     * 分页查询定时任务执行日志。
     *
     * @param queryDTO 查询条件
     * @return 执行日志分页结果
     */
    @PostMapping(value = "/log/listPageable")
    @Operation(summary = "分页查询定时任务执行日志")
    @Permission(code = "103-06-06", parentCode = "103-06-00", name = "查看任务执行日志", leafNode = GlobalConst.YES, order = 6)
    public PageResult<SysJobLogVO> listLogPageable(@Valid @RequestBody SysJobLogPageQueryDTO queryDTO) {
        return sysJobService.listLogPageable(queryDTO);
    }
}
