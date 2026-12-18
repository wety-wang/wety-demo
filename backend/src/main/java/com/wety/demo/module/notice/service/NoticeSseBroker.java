package com.wety.demo.module.notice.service;

import com.wety.demo.module.notice.vo.SysNoticeVO;
import jakarta.annotation.PreDestroy;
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
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * 基于 {@link SseEmitter} 的站内通知实时推送管理器。
 *
 * <p>按账号业务编码管理并发连接，限制单账号最大连接数防止资源耗尽；
 * 定时发送心跳帧避免 Nginx/网关空闲超时断开，并在连接结束、超时或应用停机时自动清理。</p>
 *
 * @author wety
 */
@Component
public class NoticeSseBroker {

    private static final Logger log = LoggerFactory.getLogger(NoticeSseBroker.class);

    private static final long SSE_TIMEOUT_MILLIS = 30 * 60 * 1000L;
    private static final long HEARTBEAT_INTERVAL_SECONDS = 30L;
    private static final int MAX_CONNECTIONS_PER_USER = 5;

    private final Map<String, CopyOnWriteArrayList<SseEmitter>> emittersByAccount = new ConcurrentHashMap<>();
    private final Map<String, CopyOnWriteArrayList<SseEmitter>> emittersByToken = new ConcurrentHashMap<>();
    private final Map<SseEmitter, String> tokenByEmitter = new ConcurrentHashMap<>();
    private final Map<SseEmitter, String> accountByEmitter = new ConcurrentHashMap<>();
    private final ScheduledExecutorService heartbeatScheduler;

    public NoticeSseBroker() {
        this.heartbeatScheduler = Executors.newSingleThreadScheduledExecutor(runnable -> {
            Thread thread = new Thread(runnable, "notice-sse-heartbeat");
            thread.setDaemon(true);
            return thread;
        });
        this.heartbeatScheduler.scheduleAtFixedRate(
                this::sendHeartbeat,
                HEARTBEAT_INTERVAL_SECONDS,
                HEARTBEAT_INTERVAL_SECONDS,
                TimeUnit.SECONDS
        );
    }

    /**
     * 为指定登录账号创建并注册 SSE 推送连接（不绑定具体会话 Token）。
     *
     * @param accountCode 账号业务编码
     * @return SSE 发射器
     */
    public SseEmitter subscribe(String accountCode) {
        return subscribe(accountCode, null);
    }

    /**
     * 为指定登录账号与会话 Token 创建并注册 SSE 推送连接。
     *
     * @param accountCode 账号业务编码
     * @param token       当前会话 Token（用于精准推送互踢或强退下线事件）
     * @return SSE 发射器
     */
    public SseEmitter subscribe(String accountCode, String token) {
        SseEmitter emitter = new SseEmitter(SSE_TIMEOUT_MILLIS);
        if (StringUtils.isBlank(accountCode)) {
            emitter.complete();
            return emitter;
        }
        CopyOnWriteArrayList<SseEmitter> list = emittersByAccount
                .computeIfAbsent(accountCode, k -> new CopyOnWriteArrayList<>());
        while (list.size() >= MAX_CONNECTIONS_PER_USER) {
            SseEmitter oldest = list.remove(0);
            removeTokenMapping(oldest);
            accountByEmitter.remove(oldest);
            try {
                oldest.complete();
            } catch (Exception ignored) {
                // 忽略旧连接关闭异常
            }
        }
        list.add(emitter);
        accountByEmitter.put(emitter, accountCode);

        if (StringUtils.isNotBlank(token)) {
            String trimmedToken = token.trim();
            emittersByToken.computeIfAbsent(trimmedToken, k -> new CopyOnWriteArrayList<>()).add(emitter);
            tokenByEmitter.put(emitter, trimmedToken);
        }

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
     * 向指定会话 Token 绑定的活跃 SSE 连接推送强制下线事件并关闭连接。
     *
     * @param token  被下线的会话 Token
     * @param reason 下线原因提示
     */
    public void pushSessionInvalidated(String token, String reason) {
        if (StringUtils.isBlank(token)) {
            return;
        }
        String trimmedToken = token.trim();
        CopyOnWriteArrayList<SseEmitter> emitters = emittersByToken.remove(trimmedToken);
        if (emitters == null || emitters.isEmpty()) {
            return;
        }
        String safeReason = StringUtils.defaultIfBlank(reason, "登录状态已失效，请重新登录！");
        SessionInvalidatedPayload payload = new SessionInvalidatedPayload(safeReason);
        for (SseEmitter emitter : emitters) {
            tokenByEmitter.remove(emitter);
            String accountCode = accountByEmitter.remove(emitter);
            if (StringUtils.isNotBlank(accountCode)) {
                CopyOnWriteArrayList<SseEmitter> accountEmitters = emittersByAccount.get(accountCode);
                if (accountEmitters != null) {
                    accountEmitters.remove(emitter);
                    if (accountEmitters.isEmpty()) {
                        emittersByAccount.remove(accountCode, accountEmitters);
                    }
                }
            }
            sendKickAndComplete(emitter, payload);
        }
    }

    /**
     * 向指定账号关联的所有活跃 SSE 连接推送强制下线事件并关闭连接。
     *
     * @param accountCode 账号业务编码
     * @param reason      下线原因提示
     */
    public void pushAccountInvalidated(String accountCode, String reason) {
        if (StringUtils.isBlank(accountCode)) {
            return;
        }
        CopyOnWriteArrayList<SseEmitter> emitters = emittersByAccount.remove(accountCode.trim());
        if (emitters == null || emitters.isEmpty()) {
            return;
        }
        String safeReason = StringUtils.defaultIfBlank(reason, "当前账号会话已失效，请重新登录！");
        SessionInvalidatedPayload payload = new SessionInvalidatedPayload(safeReason);
        for (SseEmitter emitter : emitters) {
            accountByEmitter.remove(emitter);
            removeTokenMapping(emitter);
            sendKickAndComplete(emitter, payload);
        }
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

    /**
     * 向所有活跃 SSE 连接发送心跳注释帧，防止空闲连接被反向代理切断。
     */
    void sendHeartbeat() {
        if (emittersByAccount.isEmpty()) {
            return;
        }
        for (Map.Entry<String, CopyOnWriteArrayList<SseEmitter>> entry : emittersByAccount.entrySet()) {
            String accountCode = entry.getKey();
            for (SseEmitter emitter : entry.getValue()) {
                try {
                    emitter.send(SseEmitter.event().comment("heartbeat"));
                } catch (Exception ex) {
                    log.debug("SSE 心跳发送失败并移除连接，accountCode={}", accountCode);
                    removeEmitter(accountCode, emitter);
                }
            }
        }
    }

    /**
     * 应用停机前主动关闭全部 SSE 连接，避免优雅停机等待长连接超时。
     */
    @PreDestroy
    public void shutdown() {
        heartbeatScheduler.shutdownNow();
        for (Map.Entry<String, CopyOnWriteArrayList<SseEmitter>> entry : emittersByAccount.entrySet()) {
            for (SseEmitter emitter : entry.getValue()) {
                try {
                    emitter.complete();
                } catch (Exception ignored) {
                    // 停机清理阶段忽略已断开连接异常
                }
            }
        }
        emittersByAccount.clear();
        emittersByToken.clear();
        tokenByEmitter.clear();
        accountByEmitter.clear();
    }

    int activeConnectionCount() {
        return emittersByAccount.values().stream().mapToInt(List::size).sum();
    }

    private void removeEmitter(String accountCode, SseEmitter emitter) {
        accountByEmitter.remove(emitter);
        removeTokenMapping(emitter);
        CopyOnWriteArrayList<SseEmitter> list = emittersByAccount.get(accountCode);
        if (list == null) {
            return;
        }
        list.remove(emitter);
        if (list.isEmpty()) {
            emittersByAccount.remove(accountCode, list);
        }
    }

    private void removeTokenMapping(SseEmitter emitter) {
        String token = tokenByEmitter.remove(emitter);
        if (StringUtils.isBlank(token)) {
            return;
        }
        CopyOnWriteArrayList<SseEmitter> tokenList = emittersByToken.get(token);
        if (tokenList != null) {
            tokenList.remove(emitter);
            if (tokenList.isEmpty()) {
                emittersByToken.remove(token, tokenList);
            }
        }
    }

    private void sendKickAndComplete(SseEmitter emitter, SessionInvalidatedPayload payload) {
        try {
            emitter.send(SseEmitter.event().name("session-kicked").data(payload));
        } catch (Exception ex) {
            log.debug("SSE 推送下线事件失败: {}", ex.getMessage());
        } finally {
            try {
                emitter.complete();
            } catch (Exception ignored) {
                // 忽略已断开连接异常
            }
        }
    }

    /**
     * 下线事件载荷。
     */
    record SessionInvalidatedPayload(String reason) {
    }
}
