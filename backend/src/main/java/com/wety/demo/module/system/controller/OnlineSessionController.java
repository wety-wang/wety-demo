package com.wety.demo.module.system.controller;

import com.wety.demo.common.constant.GlobalConst;
import com.wety.demo.common.dto.UniversalCodeDTO;
import com.wety.demo.core.annotation.OperationLog;
import com.wety.demo.core.annotation.Permission;
import com.wety.demo.core.annotation.RateLimit;
import com.wety.demo.core.annotation.RepeatSubmit;
import com.wety.demo.module.auditlog.constant.OperationType;
import com.wety.demo.module.system.dto.OnlineSessionPageQueryDTO;
import com.wety.demo.module.system.service.OnlineSessionService;
import com.wety.demo.module.system.vo.OnlineSessionVO;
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
 * 在线会话管理接口。
 */
@RestController
@RequestMapping(value = "/bac/system/online")
@Tag(name = "103-03-00 系统管理-在线用户")
@Permission(code = "103-03-00", parentCode = "103-00-00", name = "在线用户", order = 3)
public class OnlineSessionController {

    @Resource
    private OnlineSessionService onlineSessionService;

    /**
     * 分页查询当前在线会话。
     *
     * @param queryDTO 查询参数
     * @return 在线会话分页结果
     */
    @PostMapping(value = "/listPageable")
    @Operation(summary = "分页查询在线会话")
    @Permission(code = "103-03-01", parentCode = "103-03-00", name = "查看在线用户", leafNode = GlobalConst.YES, order = 1)
    public PageResult<OnlineSessionVO> listPageable(@Valid @RequestBody OnlineSessionPageQueryDTO queryDTO) {
        return onlineSessionService.listPageable(queryDTO);
    }

    /**
     * 强制下线指定在线会话。
     *
     * @param codeDTO 会话业务编码参数
     * @return 操作结果
     */
    @PostMapping(value = "/forceLogout")
    @RepeatSubmit(intervalMillis = 3000L)
    @RateLimit(count = 30, windowSeconds = 60, limitType = RateLimit.LimitType.USER)
    @Operation(summary = "强制下线在线会话")
    @Permission(code = "103-03-02", parentCode = "103-03-00", name = "强制下线", leafNode = GlobalConst.YES, order = 2)
    @OperationLog(
            operationType = OperationType.DELETE,
            spelKeys = {"dto=codeDTO"},
            descriptionTemplate = "'强制下线在线会话：' + #dto.code"
    )
    public String forceLogout(@Valid @RequestBody UniversalCodeDTO codeDTO) {
        onlineSessionService.forceLogout(codeDTO.getCode());
        return GlobalConst.SUCCESS;
    }
}
