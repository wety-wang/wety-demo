package com.wety.demo.module.notice.controller;

import com.wety.demo.common.constant.GlobalConst;
import com.wety.demo.common.dto.PageableDTO;
import com.wety.demo.common.dto.UniversalCodeDTO;
import com.wety.demo.common.entity.AccountEntity;
import com.wety.demo.core.annotation.LoginOnly;
import com.wety.demo.core.misc.AppThreadLocal;
import com.wety.demo.module.notice.service.NoticeSseBroker;
import com.wety.demo.module.notice.service.SysNoticeService;
import com.wety.demo.module.notice.vo.SysNoticeVO;
import com.wety.demo.module.notice.vo.UnreadCountVO;
import com.wety.demo.module.user.support.AuthenticationCheckerImpl;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import com.wety.demo.common.response.PageResult;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * 当前登录用户个人消息收件箱与 SSE 实时订阅接口。
 */
@RestController
@RequestMapping(value = "/bac/common/notice")
@Tag(name = "00-03-00 个人消息通知")
public class UserNoticeController {

    @Resource
    private SysNoticeService sysNoticeService;

    @Resource
    private NoticeSseBroker noticeSseBroker;

    /**
     * 建立 SSE 实时通知订阅流（使用 Header Authorization 鉴权，直接返回 {@link SseEmitter} 流对象）。
     *
     * @return SSE 发射器
     */
    @LoginOnly
    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    @Operation(summary = "订阅实时站内通知 SSE 流")
    public SseEmitter stream(HttpServletRequest request) {
        AccountEntity current = AppThreadLocal.getInstance().getCurrentAccount();
        String accountCode = current != null ? current.getCode() : null;
        String token = AuthenticationCheckerImpl.resolveToken(request);
        return noticeSseBroker.subscribe(accountCode, token);
    }

    /**
     * 分页查询个人已发布站内通知。
     *
     * @param pageableDTO 分页参数
     * @return 已发布通知分页列表
     */
    @LoginOnly
    @PostMapping(value = "/myList")
    @Operation(summary = "分页查询个人站内通知")
    public PageResult<SysNoticeVO> myList(@RequestBody(required = false) PageableDTO pageableDTO) {
        return sysNoticeService.listMyPublished(pageableDTO);
    }

    /**
     * 查询当前用户未读通知数。
     *
     * @return 未读数 VO
     */
    @LoginOnly
    @GetMapping(value = "/unreadCount")
    @Operation(summary = "查询未读通知数量")
    public UnreadCountVO unreadCount() {
        return new UnreadCountVO(sysNoticeService.countUnread());
    }

    /**
     * 将单条通知标记为已读。
     *
     * @param codeDTO 通知业务编码
     * @return 操作结果
     */
    @LoginOnly
    @PostMapping(value = "/markRead")
    @Operation(summary = "标记通知为已读")
    public String markRead(@Valid @RequestBody UniversalCodeDTO codeDTO) {
        sysNoticeService.markRead(codeDTO.getCode());
        return GlobalConst.SUCCESS;
    }

    /**
     * 将全部已发布通知标记为已读。
     *
     * @return 操作结果
     */
    @LoginOnly
    @PostMapping(value = "/markAllRead")
    @Operation(summary = "全部标记为已读")
    public String markAllRead() {
        sysNoticeService.markAllRead();
        return GlobalConst.SUCCESS;
    }
}
