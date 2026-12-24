package com.wety.demo.module.system.service;

import com.wety.demo.common.entity.AccountEntityRepository;
import com.wety.demo.common.entity.AccountSessionEntity;
import com.wety.demo.common.entity.AccountSessionEntityRepository;
import com.wety.demo.common.exception.CustomException;
import com.wety.demo.core.config.CacheConfiguration;
import com.wety.demo.module.system.dto.OnlineSessionPageQueryDTO;
import com.wety.demo.module.system.vo.OnlineSessionVO;
import com.wety.demo.module.user.support.AuthenticationCheckerImpl;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;
import com.wety.demo.common.response.PageResult;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@link OnlineSessionService} 单元测试。
 */
@ExtendWith(MockitoExtension.class)
class OnlineSessionServiceTest {

    @Mock
    private AccountSessionEntityRepository accountSessionEntityRepository;

    @Mock
    private AccountEntityRepository accountEntityRepository;

    @Mock
    private SysConfigService sysConfigService;

    @Spy
    private CacheManager cacheManager = new ConcurrentMapCacheManager(CacheConfiguration.CACHE_AUTH_SESSION);

    @InjectMocks
    private OnlineSessionService onlineSessionService;

    @BeforeEach
    void setUp() {
        cacheManager.getCache(CacheConfiguration.CACHE_AUTH_SESSION).clear();
        org.mockito.Mockito.lenient().when(sysConfigService.getSessionTimeoutMillis(1_800_000L))
                .thenReturn(1_800_000L);
    }

    @AfterEach
    void tearDown() {
        RequestContextHolder.resetRequestAttributes();
    }

    @Test
    void listPageable_shouldMaskTokenAndMarkCurrentSession() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(AuthenticationCheckerImpl.AUTHORIZATION_HEADER, "Bearer tok-1234567890abcdef");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));

        AccountSessionEntity session = new AccountSessionEntity();
        session.setCode("sess-1");
        session.setAccountCode("acc-1");
        session.setLoginName("alice");
        session.setUserName("Alice");
        session.setToken("tok-1234567890abcdef");
        session.setLoginIp("127.0.0.1");
        session.setBrowser("Chrome");
        session.setOs("Mac");
        session.setUpdateTime(new Date());

        when(accountSessionEntityRepository.findAll(any(OnlineSessionPageQueryDTO.class), any(Pageable.class)))
                .thenReturn(new PageImpl<>(Collections.singletonList(session)));

        PageResult<OnlineSessionVO> page = onlineSessionService.listPageable(new OnlineSessionPageQueryDTO());

        assertEquals(1, page.getTotalElements());
        OnlineSessionVO vo = page.getContent().get(0);
        assertEquals("tok-****cdef", vo.getMaskedToken());
        assertTrue(vo.isCurrent());
        assertFalse(vo.getMaskedToken().contains("1234567890"));
    }

    @Test
    void forceLogout_shouldRejectCurrentSession() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(AuthenticationCheckerImpl.AUTHORIZATION_HEADER, "Bearer self-token");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));

        AccountSessionEntity session = new AccountSessionEntity();
        session.setCode("sess-self");
        session.setToken("self-token");
        when(accountSessionEntityRepository.findFirstByCode("sess-self")).thenReturn(Optional.of(session));

        CustomException ex = assertThrows(CustomException.class, () -> onlineSessionService.forceLogout("sess-self"));
        assertTrue(ex.getMessage().contains("不能强制下线当前正在使用的会话"));
    }

    @Test
    void forceLogout_andInvalidateByAccountCode_shouldEvictCacheAndDeleteDb() {
        Cache cache = cacheManager.getCache(CacheConfiguration.CACHE_AUTH_SESSION);
        cache.put("other-token", "cached");

        AccountSessionEntity other = new AccountSessionEntity();
        other.setCode("sess-other");
        other.setAccountCode("acc-2");
        other.setToken("other-token");
        when(accountSessionEntityRepository.findFirstByCode("sess-other")).thenReturn(Optional.of(other));

        onlineSessionService.forceLogout("sess-other");
        assertNull(cache.get("other-token"));
        verify(accountSessionEntityRepository).delete(other);

        cache.put("tok-a", "cached-a");
        AccountSessionEntity accSession = new AccountSessionEntity();
        accSession.setAccountCode("acc-3");
        accSession.setToken("tok-a");
        when(accountSessionEntityRepository.findAllByAccountCode("acc-3")).thenReturn(List.of(accSession));

        onlineSessionService.invalidateByAccountCode("acc-3");
        assertNull(cache.get("tok-a"));
        verify(accountSessionEntityRepository).deleteByAccountCode("acc-3");
    }

    @Test
    void listPageable_andCleanExpiredSessions_shouldUseDynamicSessionTimeout() {
        when(sysConfigService.getSessionTimeoutMillis(1_800_000L)).thenReturn(120 * 60_000L);
        when(accountSessionEntityRepository.findAll(any(OnlineSessionPageQueryDTO.class), any(Pageable.class)))
                .thenReturn(new PageImpl<>(Collections.emptyList()));

        long before = System.currentTimeMillis();
        OnlineSessionPageQueryDTO query = new OnlineSessionPageQueryDTO();
        onlineSessionService.listPageable(query);
        assertTrue(query.getActiveSince().getTime() <= before - 119 * 60_000L);

        onlineSessionService.cleanExpiredSessions();
        ArgumentCaptor<Date> fallbackCaptor = ArgumentCaptor.forClass(Date.class);
        verify(accountSessionEntityRepository).deleteExpiredSessions(any(Date.class), fallbackCaptor.capture());
        assertTrue(fallbackCaptor.getValue().getTime() <= before - 119 * 60_000L);
    }
}
