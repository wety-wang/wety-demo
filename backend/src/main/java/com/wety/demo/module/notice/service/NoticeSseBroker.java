package com.wety.demo.module.notice.service;

import com.wety.demo.module.notice.vo.SysNoticeVO;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * 基于 {@link SseEmitter} 的站内通知实时推送管理器。
 *
 * <p>按账号业务编码管理并发连接，限制单账号最大连接数防止资源耗尽，
 * 并在连接结束、超时或发送异常时自动清理。</p>
 *
 * @author wety
 */
@Component
public class NoticeSseBroker {

    private static final Logger log = LoggerFactory.getLogger(NoticeSseBroker.class);

    private static final long SSE_TIMEOUT_MILLIS = 30 * 60 * 1000L;
    private static final int MAX_CONNECTIONS_PER_USER = 5;

    private final Map<String, CopyOnWriteArrayList<SseEmitter>> emittersByAccount = new ConcurrentHashMap<>();

    /**
     * 为指定登录账号创建并注册 SSE 推送连接。
     *
     * @param accountCode 账号业务编码
     * @return SSE 发射器
     */
    public SseEmitter subscribe(String accountCode) {
        SseEmitter emitter = new SseEmitter(SSE_TIMEOUT_MILLIS);
        if (StringUtils.isBlank(accountCode)) {
            emitter.complete();
            return emitter;
        }
        CopyOnWriteArrayList<SseEmitter> list = emittersByAccount
                .computeIfAbsent(accountCode, k -> new CopyOnWriteArrayList<>());
        while (list.size() >= MAX_CONNECTIONS_PER_USER) {
            SseEmitter oldest = list.remove(0);
            try {
                oldest.complete();
            } catch (Exception ignored) {
                // 忽略旧连接关闭异常
            }
        }
        list.add(emitter);

        emitter.onCompletion(() -> removeEmitter(accountCode, emitter));
        emitter.onTimeout(() -> {
            removeEmitter(accountCode, emitter);
            emitter.complete();
        });
        emitter.onError(ex -> removeEmitter(accountCode, emitter));

        try {
            emitter.send(SseEmitter.event().name("connected").data("ok"));
        } catch (IOException ex) {
            removeEmitter(accountCode, emitter);
            emitter.completeWithError(ex);
        }
        return emitter;
    }

    /**
     * 向所有在线订阅连接广播最新发布的通知公告。
     *
     * @param notice 已发布的通知 VO
     */
    public void broadcastNotice(SysNoticeVO notice) {
        if (notice == null || emittersByAccount.isEmpty()) {
            return;
        }
        for (Map.Entry<String, CopyOnWriteArrayList<SseEmitter>> entry : emittersByAccount.entrySet()) {
            String accountCode = entry.getKey();
            List<SseEmitter> emitters = entry.getValue();
            for (SseEmitter emitter : emitters) {
                try {
                    emitter.send(SseEmitter.event().name("notice").data(notice));
                } catch (Exception ex) {
                    log.debug("SSE 推送失败并移除连接，accountCode={}", accountCode);
                    removeEmitter(accountCode, emitter);
                }
            }
        }
    }

    int activeConnectionCount() {
        return emittersByAccount.values().stream().mapToInt(List::size).sum();
    }

    private void removeEmitter(String accountCode, SseEmitter emitter) {
        CopyOnWriteArrayList<SseEmitter> list = emittersByAccount.get(accountCode);
        if (list == null) {
            return;
        }
        list.remove(emitter);
        if (list.isEmpty()) {
            emittersByAccount.remove(accountCode, list);
        }
    }
}
