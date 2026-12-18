package com.wety.demo.module.notice.service;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * {@link NoticeSseBroker} 心跳保活、定向下线推送与停机连接清理单元测试。
 */
class NoticeSseBrokerTest {

    private final NoticeSseBroker broker = new NoticeSseBroker();

    @AfterEach
    void tearDown() {
        broker.shutdown();
    }

    @Test
    void subscribeHeartbeatAndShutdown_shouldManageEmittersSafely() {
        SseEmitter emitter = broker.subscribe("acc-1", "tok-1");
        assertNotNull(emitter);
        assertEquals(1, broker.activeConnectionCount());

        broker.sendHeartbeat();
        assertEquals(1, broker.activeConnectionCount());

        broker.shutdown();
        assertEquals(0, broker.activeConnectionCount());
    }

    @Test
    void pushSessionInvalidated_shouldCloseTargetTokenOnlyAndKeepOtherTokens() {
        broker.subscribe("acc-1", "tok-old");
        broker.subscribe("acc-1", "tok-new");
        assertEquals(2, broker.activeConnectionCount());

        broker.pushSessionInvalidated("tok-old", "您的账号已在其他地方登录，请重新登录！");
        assertEquals(1, broker.activeConnectionCount());

        broker.pushAccountInvalidated("acc-1", "当前账号会话已失效，请重新登录！");
        assertEquals(0, broker.activeConnectionCount());
    }
}
