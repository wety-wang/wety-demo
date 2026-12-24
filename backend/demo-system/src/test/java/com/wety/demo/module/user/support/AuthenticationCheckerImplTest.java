package com.wety.demo.module.user.support;

import com.wety.demo.common.constant.GlobalConst;
import com.wety.demo.common.entity.AccountEntity;
import com.wety.demo.common.entity.AccountEntityRepository;
import com.wety.demo.common.entity.AccountSessionEntity;
import com.wety.demo.common.entity.AccountSessionEntityRepository;
import com.wety.demo.core.config.CacheConfiguration;
import com.wety.demo.module.auditlog.service.LoginLogService;
import com.wety.demo.module.system.service.SysConfigService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.cache.CacheManager;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;
import org.springframework.mock.web.MockHttpServletRequest;

import java.util.Date;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@link AuthenticationCheckerImpl} 单元测试。
 */
@ExtendWith(MockitoExtension.class)
class AuthenticationCheckerImplTest {

    @Mock
    private AccountEntityRepository accountEntityRepository;

    @Mock
    private AccountSessionEntityRepository accountSessionRepository;

    @Mock
    private LoginLogService loginLogService;

    @Mock
    private SysConfigService sysConfigService;

    @Spy
    private CacheManager cacheManager = new ConcurrentMapCacheManager(CacheConfiguration.CACHE_AUTH_SESSION);

    @InjectMocks
    private AuthenticationCheckerImpl authenticationChecker;

    @BeforeEach
    void setUp() {
        cacheManager.getCache(CacheConfiguration.CACHE_AUTH_SESSION).clear();
        org.mockito.Mockito.lenient().when(sysConfigService.getSessionTimeoutMillis(1_800_000L))
                .thenReturn(1_800_000L);
    }

    @Test
    void checkAuthentication_shouldAcceptBearerTokenAndThrottleSessionRefresh() {
        AccountSessionEntity session = new AccountSessionEntity();
        session.setAccountCode("acc-1");
        session.setToken("tok-abc");
        session.setUpdateTime(new Date(System.currentTimeMillis() - 60_000L)); // 1 分钟前，未到 5 分钟刷新阈值

        AccountEntity account = new AccountEntity();
        account.setCode("acc-1");
        account.setLoginName("alice");
        account.setDeleted(GlobalConst.NOT);
        account.setDisabled(GlobalConst.NOT);

        when(accountSessionRepository.findFirstByTokenOrderByIdDesc("tok-abc")).thenReturn(Optional.of(session));
        when(accountEntityRepository.findByCodeAndDeleted("acc-1", GlobalConst.NOT)).thenReturn(Optional.of(account));

        MockHttpServletRequest req1 = new MockHttpServletRequest("GET", "/bac/common/queryAccount");
        req1.addHeader("Authorization", "Bearer tok-abc");
        AccountEntity res1 = authenticationChecker.checkAuthentication(req1);
        assertNotNull(res1);
        assertEquals("acc-1", res1.getCode());

        // 第二次命中缓存，不应再查询 DB 或触发续期写库
        MockHttpServletRequest req2 = new MockHttpServletRequest("GET", "/bac/common/queryAccount");
        req2.addHeader("Authorization", "tok-abc"); // 同时验证兼容裸 Token
        AccountEntity res2 = authenticationChecker.checkAuthentication(req2);
        assertNotNull(res2);

        verify(accountSessionRepository, times(1)).findFirstByTokenOrderByIdDesc("tok-abc");
        verify(accountSessionRepository, never()).save(any());
        verify(loginLogService, never()).updateLastOperationTimeAsync(any());
    }

    @Test
    void checkAuthentication_shouldRefreshSessionWhenIntervalElapsed() {
        AccountSessionEntity session = new AccountSessionEntity();
        session.setAccountCode("acc-2");
        session.setToken("tok-old");
        session.setUpdateTime(new Date(System.currentTimeMillis() - 360_000L)); // 6 分钟前，超过 5 分钟刷新阈值

        AccountEntity account = new AccountEntity();
        account.setCode("acc-2");
        account.setLoginName("bob");
        account.setDeleted(GlobalConst.NOT);
        account.setDisabled(GlobalConst.NOT);

        when(accountSessionRepository.findFirstByTokenOrderByIdDesc("tok-old")).thenReturn(Optional.of(session));
        when(accountEntityRepository.findByCodeAndDeleted("acc-2", GlobalConst.NOT)).thenReturn(Optional.of(account));

        MockHttpServletRequest req = new MockHttpServletRequest("GET", "/bac/org/user/query");
        req.addHeader("Authorization", "Bearer tok-old");
        AccountEntity res = authenticationChecker.checkAuthentication(req);

        assertNotNull(res);
        verify(accountSessionRepository, times(1)).save(session);
        verify(loginLogService, times(1)).updateLastOperationTimeAsync("acc-2");
    }

    @Test
    void checkAuthentication_shouldRejectMissingHeaderOrExpiredSession() {
        MockHttpServletRequest noHeaderReq = new MockHttpServletRequest("GET", "/bac/common/queryAccount");
        assertNull(authenticationChecker.checkAuthentication(noHeaderReq));

        AccountSessionEntity expired = new AccountSessionEntity();
        expired.setAccountCode("acc-3");
        expired.setToken("tok-exp");
        expired.setUpdateTime(new Date(System.currentTimeMillis() - 2_000_000L)); // > 30 min
        when(accountSessionRepository.findFirstByTokenOrderByIdDesc("tok-exp")).thenReturn(Optional.of(expired));

        MockHttpServletRequest expiredReq = new MockHttpServletRequest("GET", "/bac/common/queryAccount");
        expiredReq.addHeader("Authorization", "Bearer tok-exp");
        assertNull(authenticationChecker.checkAuthentication(expiredReq));
    }

    @Test
    void checkAuthentication_shouldApplyDynamicSessionTimeoutForEvictionAndRenewal() {
        // 1. 缓存会话 15 分钟前活跃，动态将超时时间调小至 10 分钟时立即失效
        AccountEntity activeAcc = new AccountEntity();
        activeAcc.setCode("acc-dyn");
        activeAcc.setLoginName("dyn");
        activeAcc.setDeleted(GlobalConst.NOT);
        activeAcc.setDisabled(GlobalConst.NOT);
        cacheManager.getCache(CacheConfiguration.CACHE_AUTH_SESSION).put(
                "tok-shrink",
                new AuthenticationCheckerImpl.CachedAuthSession(
                        activeAcc, "tok-shrink", System.currentTimeMillis() - 15 * 60_000L)
        );
        when(sysConfigService.getSessionTimeoutMillis(1_800_000L)).thenReturn(10 * 60_000L);

        MockHttpServletRequest shrinkReq = new MockHttpServletRequest("GET", "/bac/common/queryAccount");
        shrinkReq.addHeader("Authorization", "Bearer tok-shrink");
        assertNull(authenticationChecker.checkAuthentication(shrinkReq));
        assertNull(cacheManager.getCache(CacheConfiguration.CACHE_AUTH_SESSION).get("tok-shrink"));

        // 2. 数据库会话 40 分钟前活跃，动态将超时时间调大至 60 分钟时仍有效并按 60 分钟续期
        AccountSessionEntity extendedSession = new AccountSessionEntity();
        extendedSession.setAccountCode("acc-dyn");
        extendedSession.setToken("tok-extend");
        extendedSession.setUpdateTime(new Date(System.currentTimeMillis() - 40 * 60_000L));

        when(sysConfigService.getSessionTimeoutMillis(1_800_000L)).thenReturn(60 * 60_000L);
        when(accountSessionRepository.findFirstByTokenOrderByIdDesc("tok-extend"))
                .thenReturn(Optional.of(extendedSession));
        when(accountEntityRepository.findByCodeAndDeleted("acc-dyn", GlobalConst.NOT))
                .thenReturn(Optional.of(activeAcc));

        MockHttpServletRequest extendReq = new MockHttpServletRequest("GET", "/bac/common/queryAccount");
        extendReq.addHeader("Authorization", "Bearer tok-extend");
        AccountEntity authed = authenticationChecker.checkAuthentication(extendReq);
        assertNotNull(authed);
        verify(accountSessionRepository, times(1)).save(extendedSession);
        long renewWindow = extendedSession.getExpireTime().getTime() - extendedSession.getUpdateTime().getTime();
        assertEquals(60 * 60_000L, renewWindow);
    }
}
