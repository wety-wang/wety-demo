package com.wety.demo.module.biz.sample.controller;

import com.wety.demo.common.constant.OperationType;
import com.wety.demo.common.response.PageResult;
import com.wety.demo.core.annotation.LoginOnly;
import com.wety.demo.core.annotation.OperationLog;
import com.wety.demo.module.biz.sample.dto.BizSampleAddDTO;
import com.wety.demo.module.biz.sample.dto.BizSampleDetailQueryDTO;
import com.wety.demo.module.biz.sample.dto.BizSampleQueryDTO;
import com.wety.demo.module.biz.sample.service.BizSampleService;
import com.wety.demo.module.biz.sample.vo.BizSampleOperationVO;
import com.wety.demo.module.biz.sample.vo.BizSampleVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 二开业务模块示例控制器。
 *
 * <p>默认通过 {@code application.biz-sample.enabled=true} 按需开启，避免占位示例暴露至生产接口；
 * 正式开发新业务时可移除 {@link ConditionalOnProperty} 并将 {@link LoginOnly} 替换为细粒度 {@code @Permission}。</p>
 */
@Tag(name = "业务示例", description = "demo-biz 二开业务模块规范示例")
@RestController
@RequestMapping(value = "/bac/biz/sample")
@ConditionalOnProperty(name = "application.biz-sample.enabled", havingValue = "true")
public class BizSampleController {

    private final BizSampleService bizSampleService;

    public BizSampleController(BizSampleService bizSampleService) {
        this.bizSampleService = bizSampleService;
    }

    /**
     * 分页查询业务示例。
     *
     * @param dto 查询条件
     * @return 分页结果
     */
    @Operation(summary = "分页查询业务示例")
    @LoginOnly
    @PostMapping(value = "/list")
    public PageResult<BizSampleVO> list(@Valid @RequestBody BizSampleQueryDTO dto) {
        return bizSampleService.query(dto);
    }

    /**
     * 查询业务示例详情。
     *
     * @param dto 详情查询参数
     * @return 业务示例详情
     */
    @Operation(summary = "查询业务示例详情")
    @LoginOnly
    @GetMapping(value = "/get")
    public BizSampleVO get(@Valid @ModelAttribute BizSampleDetailQueryDTO dto) {
        return bizSampleService.get(dto);
    }

    /**
     * 新增业务示例。
     *
     * @param dto 新增入参
     * @return 操作结果
     */
    @Operation(summary = "新增业务示例")
    @LoginOnly
    @OperationLog(
            operationType = OperationType.CREATE,
            spelKeys = {"title=dto.title"},
            descriptionTemplate = "'新增业务示例：' + #title"
    )
    @PostMapping(value = "/add")
    public BizSampleOperationVO add(@Valid @RequestBody BizSampleAddDTO dto) {
        return bizSampleService.addSample(dto);
    }
}
