package com.wety.demo.module.common.service;

import com.wety.demo.common.constant.GlobalConst;
import com.wety.demo.common.entity.AccountEntity;
import com.wety.demo.common.entity.AccountEntityRepository;
import com.wety.demo.common.entity.AccountSessionEntity;
import com.wety.demo.common.entity.AccountSessionEntityRepository;
import com.wety.demo.common.entity.DeptEntityRepository;
import com.wety.demo.common.exception.CustomException;
import com.wety.demo.common.util.SM2Utils;
import com.wety.demo.core.config.CacheConfiguration;
import com.wety.demo.core.misc.AppThreadLocal;
import com.wety.demo.module.auditlog.service.LoginLogService;
import com.wety.demo.module.common.dto.EditPasswordDTO;
import com.wety.demo.module.common.dto.LoginDTO;
import com.wety.demo.module.common.dto.UpdateProfileDTO;
import com.wety.demo.module.common.vo.AccountVo;
import com.wety.demo.module.common.vo.CaptchaVO;
import com.wety.demo.module.notice.service.NoticeSseBroker;
import com.wety.demo.module.system.service.SysConfigService;
import com.wety.demo.module.user.service.UserService;
import com.wety.demo.module.user.vo.AccountDetailVO;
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
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@link LoginService} 单元测试。
 */
@ExtendWith(MockitoExtension.class)
class LoginServiceTest {

    @Mock
    private AccountSessionEntityRepository accountSessionEntityRepository;

    @Mock
    private AccountEntityRepository accountEntityRepository;

    @Mock
    private LoginLogService loginLogService;

    @Mock
    private DeptEntityRepository deptEntityRepository;

    @Mock
    private SysConfigService sysConfigService;

    @Mock
    private UserService userService;

    @Mock
    private NoticeSseBroker noticeSseBroker;

    @Spy
    private CacheManager cacheManager = new ConcurrentMapCacheManager(
            CacheConfiguration.CACHE_CAPTCHA,
            CacheConfiguration.CACHE_AUTH_SESSION,
            CacheConfiguration.CACHE_LOGIN_FAIL_COUNT,
            CacheConfiguration.CACHE_KICKED_SESSION
    );

    @Spy
    private PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @InjectMocks
    private LoginService loginService;

    private Cache captchaCache;

    @BeforeEach
    void setUp() {
        captchaCache = cacheManager.getCache(CacheConfiguration.CACHE_CAPTCHA);
        captchaCache.clear();
        cacheManager.getCache(CacheConfiguration.CACHE_AUTH_SESSION).clear();
        cacheManager.getCache(CacheConfiguration.CACHE_LOGIN_FAIL_COUNT).clear();
        cacheManager.getCache(CacheConfiguration.CACHE_KICKED_SESSION).clear();
        ReflectionTestUtils.setField(loginService, "allowConcurrentSession", false);
        lenient().when(sysConfigService.getBooleanValue(SysConfigService.KEY_LOGIN_CAPTCHA_ENABLED, true))
                .thenReturn(true);
        lenient().when(sysConfigService.getIntValue(SysConfigService.KEY_PASSWORD_MIN_LENGTH, 6, 6, 32))
                .thenReturn(6);
        lenient().when(sysConfigService.getBooleanValue(SysConfigService.KEY_SESSION_ALLOW_CONCURRENT, false))
                .thenReturn(false);
        lenient().when(sysConfigService.getIntValue(
                SysConfigService.KEY_LOGIN_FAIL_MAX_ATTEMPTS, 5, 1, 100))
                .thenReturn(5);
        lenient().when(sysConfigService.getIntValue(
                SysConfigService.KEY_LOGIN_FAIL_LOCK_MINUTES, 15, 1, 1440))
                .thenReturn(15);
        lenient().when(sysConfigService.getSessionTimeoutMillis(1_800_000L))
                .thenReturn(1_800_000L);
    }

    @AfterEach
    void tearDown() {
        RequestContextHolder.resetRequestAttributes();
        AppThreadLocal.getInstance().removeBinding();
    }

    @Test
    void checkImage_shouldEvictCaptchaCodeWhenMismatch() {
        captchaCache.put("key-1", "ABCD");

        assertThrows(CustomException.class, () -> loginService.checkImage("key-1", "WXYZ"));
        assertNull(captchaCache.get("key-1", String.class));
    }

    @Test
    void generateCaptcha_shouldReturnDataUrlAndStoreCodeInCache() {
        CaptchaVO captcha = loginService.generateCaptcha();
        assertNotNull(captcha.getCaptchaKey());
        assertNotNull(captcha.getImageBase64());
        assertTrue(captcha.getImageBase64().startsWith("data:image/jpeg;base64,"));
        assertNotNull(captchaCache.get(captcha.getCaptchaKey(), String.class));
    }

    @Test
    void login_shouldInvalidateCaptchaAndThrowWhenAccountNotFound() {
        captchaCache.put("key-2", "ABCD");

        LoginDTO dto = new LoginDTO();
        dto.setLoginName("nonexistent");
        dto.setPassword("encrypted");
        dto.setCheckCode("abcd");
        dto.setCaptchaKey("key-2");

        when(accountEntityRepository.findByLoginNameAndDeleted("nonexistent", GlobalConst.NOT))
                .thenReturn(Optional.empty());

        CustomException ex = assertThrows(CustomException.class, () -> loginService.login(dto));
        assertEquals(400, ex.getCode());
        assertNull(captchaCache.get("key-2", String.class));
        verify(loginLogService).addAuditLog("nonexistent", null, false);
    }

    @Test
    void login_shouldLockAccountAfterFiveFailedAttemptsAndUnlockOnSuccess() {
        AccountEntity account = new AccountEntity();
        account.setCode("acc-1");
        account.setLoginName("alice");
        account.setUserName("Alice");
        account.setPassword(passwordEncoder.encode("RightPass1"));
        account.setDisabled(GlobalConst.NOT);
        account.setDeleted(GlobalConst.NOT);
        account.setSuperAdmin(GlobalConst.NOT);

        when(accountEntityRepository.findByLoginNameAndDeleted("alice", GlobalConst.NOT))
                .thenReturn(Optional.of(account));

        for (int i = 1; i <= 5; i++) {
            String key = "k-" + i;
            captchaCache.put(key, "1234");
            LoginDTO dto = new LoginDTO();
            dto.setLoginName("alice");
            dto.setPassword(SM2Utils.encrypt("WrongPass"));
            dto.setCheckCode("1234");
            dto.setCaptchaKey(key);
            assertThrows(CustomException.class, () -> loginService.login(dto));
        }

        // 第 6 次即使密码正确也应被锁定拦截
        captchaCache.put("k-6", "1234");
        LoginDTO lockedAttempt = new LoginDTO();
        lockedAttempt.setLoginName("alice");
        lockedAttempt.setPassword(SM2Utils.encrypt("RightPass1"));
        lockedAttempt.setCheckCode("1234");
        lockedAttempt.setCaptchaKey("k-6");
        CustomException lockedEx = assertThrows(CustomException.class, () -> loginService.login(lockedAttempt));
        assertTrue(lockedEx.getMessage().contains("锁定"));

        // 清空失败计数后可正常登录成功
        cacheManager.getCache(CacheConfiguration.CACHE_LOGIN_FAIL_COUNT).evict("alice");
        captchaCache.put("k-7", "1234");
        LoginDTO validAttempt = new LoginDTO();
        validAttempt.setLoginName("alice");
        validAttempt.setPassword(SM2Utils.encrypt("RightPass1"));
        validAttempt.setCheckCode("1234");
        validAttempt.setCaptchaKey("k-7");

        when(accountSessionEntityRepository.findAllByAccountCode("acc-1"))
                .thenReturn(Collections.emptyList());

        AccountVo vo = loginService.login(validAttempt);
        assertNotNull(vo);
        assertNotNull(vo.getToken());
        assertEquals("alice", vo.getLoginName());
        verify(loginLogService).addAuditLog(eq("alice"), eq(account), eq(true));
    }

    @Test
    void editPassword_shouldValidateOldPasswordComplexityAndEvictSession() {
        AccountEntity current = new AccountEntity();
        current.setCode("acc-1");
        current.setLoginName("alice");
        current.setUserName("Alice");
        current.setPassword(passwordEncoder.encode("OldPass123"));
        current.setDeleted(GlobalConst.NOT);
        AppThreadLocal.getInstance().putCurrentAccount(current);

        when(accountEntityRepository.findByCodeAndDeleted("acc-1", GlobalConst.NOT))
                .thenReturn(Optional.of(current));

        // 1. 新密码与旧密码相同应拒绝
        EditPasswordDTO samePassDto = new EditPasswordDTO();
        samePassDto.setCurrentPassword(SM2Utils.encrypt("OldPass123"));
        samePassDto.setNewPassword(SM2Utils.encrypt("OldPass123"));
        assertThrows(CustomException.class, () -> loginService.editPassword(samePassDto));

        // 2. 新密码过短应拒绝
        EditPasswordDTO shortPassDto = new EditPasswordDTO();
        shortPassDto.setCurrentPassword(SM2Utils.encrypt("OldPass123"));
        shortPassDto.setNewPassword(SM2Utils.encrypt("123"));
        assertThrows(CustomException.class, () -> loginService.editPassword(shortPassDto));

        // 3. 合法新密码应更新密码并清理该账号全部会话缓存与 DB
        AccountSessionEntity session = new AccountSessionEntity();
        session.setAccountCode("acc-1");
        session.setToken("tok-1");
        cacheManager.getCache(CacheConfiguration.CACHE_AUTH_SESSION).put("tok-1", "cached");
        when(accountSessionEntityRepository.findAllByAccountCode("acc-1"))
                .thenReturn(List.of(session));

        EditPasswordDTO validDto = new EditPasswordDTO();
        validDto.setCurrentPassword(SM2Utils.encrypt("OldPass123"));
        validDto.setNewPassword(SM2Utils.encrypt("NewPass123"));
        loginService.editPassword(validDto);

        verify(accountEntityRepository).updatePasswordByCode(any(String.class), eq("acc-1"));
        verify(accountSessionEntityRepository).deleteByAccountCode("acc-1");
        assertNull(cacheManager.getCache(CacheConfiguration.CACHE_AUTH_SESSION).get("tok-1"));
    }

    @Test
    void login_shouldAllowWithoutCaptchaWhenCaptchaSwitchDisabled() {
        when(sysConfigService.getBooleanValue(SysConfigService.KEY_LOGIN_CAPTCHA_ENABLED, true))
                .thenReturn(false);

        AccountEntity account = new AccountEntity();
        account.setCode("acc-2");
        account.setLoginName("bob");
        account.setUserName("Bob");
        account.setPassword(passwordEncoder.encode("RightPass1"));
        account.setDisabled(GlobalConst.NOT);
        account.setDeleted(GlobalConst.NOT);
        account.setSuperAdmin(GlobalConst.NOT);

        when(accountEntityRepository.findByLoginNameAndDeleted("bob", GlobalConst.NOT))
                .thenReturn(Optional.of(account));
        when(accountSessionEntityRepository.findAllByAccountCode("acc-2"))
                .thenReturn(Collections.emptyList());

        LoginDTO dto = new LoginDTO();
        dto.setLoginName("bob");
        dto.setPassword(SM2Utils.encrypt("RightPass1"));

        AccountVo vo = loginService.login(dto);
        assertNotNull(vo);
        assertNotNull(vo.getToken());
        assertEquals(32, vo.getToken().length());
        assertEquals("bob", vo.getLoginName());
    }

    @Test
    void login_shouldRejectMissingCaptchaWhenCaptchaSwitchEnabled() {
        when(sysConfigService.getBooleanValue(SysConfigService.KEY_LOGIN_CAPTCHA_ENABLED, true))
                .thenReturn(true);

        LoginDTO dto = new LoginDTO();
        dto.setLoginName("bob");
        dto.setPassword(SM2Utils.encrypt("RightPass1"));

        CustomException ex = assertThrows(CustomException.class, () -> loginService.login(dto));
        assertEquals(400, ex.getCode());
        assertTrue(ex.getMessage().contains("验证码"));
    }

    @Test
    void editPassword_shouldEnforceConfiguredMinLengthAndFallbackWhenConfigMissing() {
        AccountEntity current = new AccountEntity();
        current.setCode("acc-1");
        current.setLoginName("alice");
        current.setUserName("Alice");
        current.setPassword(passwordEncoder.encode("OldPass123"));
        current.setDeleted(GlobalConst.NOT);
        AppThreadLocal.getInstance().putCurrentAccount(current);

        when(accountEntityRepository.findByCodeAndDeleted("acc-1", GlobalConst.NOT))
                .thenReturn(Optional.of(current));
        when(sysConfigService.getIntValue(SysConfigService.KEY_PASSWORD_MIN_LENGTH, 6, 6, 32))
                .thenReturn(10);

        EditPasswordDTO tooShortForConfig = new EditPasswordDTO();
        tooShortForConfig.setCurrentPassword(SM2Utils.encrypt("OldPass123"));
        tooShortForConfig.setNewPassword(SM2Utils.encrypt("Pass1234")); // 8 位，小于配置的 10 位

        CustomException ex = assertThrows(CustomException.class, () -> loginService.editPassword(tooShortForConfig));
        assertTrue(ex.getMessage().contains("10"));

        // 未注入 SysConfigService 时应优雅兜底到默认 6 位
        ReflectionTestUtils.setField(loginService, "sysConfigService", null);
        when(accountSessionEntityRepository.findAllByAccountCode("acc-1"))
                .thenReturn(Collections.emptyList());
        EditPasswordDTO fallbackValid = new EditPasswordDTO();
        fallbackValid.setCurrentPassword(SM2Utils.encrypt("OldPass123"));
        fallbackValid.setNewPassword(SM2Utils.encrypt("Pass1234"));
        loginService.editPassword(fallbackValid);
        verify(accountEntityRepository).updatePasswordByCode(any(String.class), eq("acc-1"));
    }

    @Test
    void updateProfile_shouldUpdateAccountRefreshThreadLocalAndEvictSessionCache() {
        AccountEntity current = new AccountEntity();
        current.setCode("acc-profile");
        current.setLoginName("alice");
        current.setUserName("Old Name");
        current.setEmail("old@example.com");
        current.setPhoneNumber("13800138000");
        current.setDeleted(GlobalConst.NOT);
        AppThreadLocal.getInstance().putCurrentAccount(current);

        when(accountEntityRepository.findByCodeAndDeleted("acc-profile", GlobalConst.NOT))
                .thenReturn(Optional.of(current));
        when(accountEntityRepository.save(any(AccountEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        AccountSessionEntity session = new AccountSessionEntity();
        session.setAccountCode("acc-profile");
        session.setToken("tok-profile");
        cacheManager.getCache(CacheConfiguration.CACHE_AUTH_SESSION).put("tok-profile", "cachedSession");
        when(accountSessionEntityRepository.findAllByAccountCode("acc-profile"))
                .thenReturn(List.of(session));

        when(userService.queryAccount()).thenAnswer(invocation -> {
            AccountEntity threadLocalAccount = AppThreadLocal.getInstance().getCurrentAccount();
            return new AccountDetailVO(threadLocalAccount);
        });

        UpdateProfileDTO dto = new UpdateProfileDTO();
        dto.setUserName(" New Name ");
        dto.setEmail("   ");
        dto.setPhoneNumber("13900139000");

        AccountDetailVO detail = loginService.updateProfile(dto);

        assertEquals("New Name", detail.getUserName());
        assertNull(detail.getEmail());
        assertEquals("13900139000", detail.getPhoneNumber());
        assertEquals("New Name", AppThreadLocal.getInstance().getCurrentAccount().getUserName());
        assertNull(cacheManager.getCache(CacheConfiguration.CACHE_AUTH_SESSION).get("tok-profile"));
    }

    @Test
    void login_singleSessionMode_shouldKickOldTokenAndMarkKickedCache() {
        when(sysConfigService.getBooleanValue(SysConfigService.KEY_LOGIN_CAPTCHA_ENABLED, true))
                .thenReturn(false);

        AccountEntity account = new AccountEntity();
        account.setCode("acc-kick");
        account.setLoginName("kicker");
        account.setUserName("Kicker");
        account.setPassword(passwordEncoder.encode("RightPass1"));
        account.setDisabled(GlobalConst.NOT);
        account.setDeleted(GlobalConst.NOT);
        account.setSuperAdmin(GlobalConst.NOT);

        AccountSessionEntity oldSession = new AccountSessionEntity();
        oldSession.setAccountCode("acc-kick");
        oldSession.setToken("old-tok-1");
        cacheManager.getCache(CacheConfiguration.CACHE_AUTH_SESSION).put("old-tok-1", "cached");

        when(accountEntityRepository.findByLoginNameAndDeleted("kicker", GlobalConst.NOT))
                .thenReturn(Optional.of(account));
        when(accountSessionEntityRepository.findAllByAccountCode("acc-kick"))
                .thenReturn(List.of(oldSession));

        LoginDTO dto = new LoginDTO();
        dto.setLoginName("kicker");
        dto.setPassword(SM2Utils.encrypt("RightPass1"));

        AccountVo vo = loginService.login(dto);
        assertNotNull(vo.getToken());
        verify(accountSessionEntityRepository).deleteByAccountCode("acc-kick");
        verify(noticeSseBroker).pushSessionInvalidated(eq("old-tok-1"), any(String.class));
        assertNull(cacheManager.getCache(CacheConfiguration.CACHE_AUTH_SESSION).get("old-tok-1"));
        assertEquals("1", cacheManager.getCache(CacheConfiguration.CACHE_KICKED_SESSION).get("old-tok-1", String.class));
    }

    @Test
    void login_concurrentSessionMode_shouldPreservePreviousAndLogoutCurrentOnly() {
        when(sysConfigService.getBooleanValue(SysConfigService.KEY_SESSION_ALLOW_CONCURRENT, false))
                .thenReturn(true);
        when(sysConfigService.getBooleanValue(SysConfigService.KEY_LOGIN_CAPTCHA_ENABLED, true))
                .thenReturn(false);

        AccountEntity account = new AccountEntity();
        account.setCode("acc-multi");
        account.setLoginName("multi");
        account.setUserName("Multi");
        account.setPassword(passwordEncoder.encode("RightPass1"));
        account.setDisabled(GlobalConst.NOT);
        account.setDeleted(GlobalConst.NOT);
        account.setSuperAdmin(GlobalConst.NOT);

        when(accountEntityRepository.findByLoginNameAndDeleted("multi", GlobalConst.NOT))
                .thenReturn(Optional.of(account));

        LoginDTO dto = new LoginDTO();
        dto.setLoginName("multi");
        dto.setPassword(SM2Utils.encrypt("RightPass1"));

        AccountVo vo = loginService.login(dto);
        assertNotNull(vo.getToken());
        verify(accountSessionEntityRepository, never()).deleteByAccountCode("acc-multi");
        verify(noticeSseBroker, never()).pushSessionInvalidated(any(String.class), any(String.class));

        // 退出当前请求携带的 Token 时，仅清理当前会话记录，不按 accountCode 全部清理
        AccountSessionEntity currentSession = new AccountSessionEntity();
        currentSession.setAccountCode("acc-multi");
        currentSession.setToken("tok-device-2");
        cacheManager.getCache(CacheConfiguration.CACHE_AUTH_SESSION).put("tok-device-2", "cached-2");
        cacheManager.getCache(CacheConfiguration.CACHE_AUTH_SESSION).put("tok-device-1", "cached-1");

        AppThreadLocal.getInstance().putCurrentAccount(account);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer tok-device-2");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
        when(accountSessionEntityRepository.findFirstByTokenOrderByIdDesc("tok-device-2"))
                .thenReturn(Optional.of(currentSession));

        loginService.logout();

        verify(accountSessionEntityRepository).delete(currentSession);
        verify(accountSessionEntityRepository, never()).deleteByAccountCode("acc-multi");
        assertNull(cacheManager.getCache(CacheConfiguration.CACHE_AUTH_SESSION).get("tok-device-2"));
        assertNotNull(cacheManager.getCache(CacheConfiguration.CACHE_AUTH_SESSION).get("tok-device-1"));
    }

    @Test
    void login_shouldEnforceIpBlacklistAndWhitelistRules() {
        when(sysConfigService.getStringValue(SysConfigService.KEY_SECURITY_IP_BLACKLIST, ""))
                .thenReturn("203.0.113.0/24");
        AppThreadLocal.getInstance().setClientIp("203.0.113.55");

        LoginDTO dto = new LoginDTO();
        dto.setLoginName("admin");
        dto.setPassword(SM2Utils.encrypt("RightPass1"));

        CustomException blackEx = assertThrows(CustomException.class, () -> loginService.login(dto));
        assertEquals(403, blackEx.getCode());
        assertEquals("当前 IP 已被列入登录黑名单，禁止登录", blackEx.getMessage());
        verify(loginLogService).addAuditLog(eq("admin"), eq(null), eq("客户端IP已被列入黑名单，禁止登录"), eq(GlobalConst.FAIL));

        when(sysConfigService.getStringValue(SysConfigService.KEY_SECURITY_IP_BLACKLIST, ""))
                .thenReturn("");
        when(sysConfigService.getStringValue(SysConfigService.KEY_SECURITY_IP_WHITELIST, ""))
                .thenReturn("10.0.0.0/8");

        CustomException whiteEx = assertThrows(CustomException.class, () -> loginService.login(dto));
        assertEquals(403, whiteEx.getCode());
        assertEquals("当前 IP 不在登录白名单内，禁止登录", whiteEx.getMessage());
        verify(loginLogService).addAuditLog(eq("admin"), eq(null), eq("客户端IP不在登录白名单内，禁止登录"), eq(GlobalConst.FAIL));
    }

    @Test
    void login_shouldUseDynamicFailPolicyAndSessionTimeout() {
        when(sysConfigService.getBooleanValue(SysConfigService.KEY_LOGIN_CAPTCHA_ENABLED, true))
                .thenReturn(false);
        when(sysConfigService.getIntValue(SysConfigService.KEY_LOGIN_FAIL_MAX_ATTEMPTS, 5, 1, 100))
                .thenReturn(2);
        when(sysConfigService.getIntValue(SysConfigService.KEY_LOGIN_FAIL_LOCK_MINUTES, 15, 1, 1440))
                .thenReturn(5);
        when(sysConfigService.getSessionTimeoutMillis(1_800_000L))
                .thenReturn(60 * 60_000L);

        AccountEntity account = new AccountEntity();
        account.setCode("acc-dyn");
        account.setLoginName("dynamic");
        account.setUserName("Dynamic");
        account.setPassword(passwordEncoder.encode("RightPass1"));
        account.setDisabled(GlobalConst.NOT);
        account.setDeleted(GlobalConst.NOT);
        account.setSuperAdmin(GlobalConst.NOT);

        when(accountEntityRepository.findByLoginNameAndDeleted("dynamic", GlobalConst.NOT))
                .thenReturn(Optional.of(account));

        LoginDTO wrongDto = new LoginDTO();
        wrongDto.setLoginName("dynamic");
        wrongDto.setPassword(SM2Utils.encrypt("WrongPass"));
        assertThrows(CustomException.class, () -> loginService.login(wrongDto));
        assertThrows(CustomException.class, () -> loginService.login(wrongDto));

        // 达到动态阈值 2 次后应锁定并提示 5 分钟
        LoginDTO rightDto = new LoginDTO();
        rightDto.setLoginName("dynamic");
        rightDto.setPassword(SM2Utils.encrypt("RightPass1"));
        CustomException lockedEx = assertThrows(CustomException.class, () -> loginService.login(rightDto));
        assertTrue(lockedEx.getMessage().contains("5 分钟"));

        // 模拟上次失败距今已 6 分钟：当锁定时长仍为 60 分钟时继续锁定；调小为 5 分钟时自动解锁
        Cache failCache = cacheManager.getCache(CacheConfiguration.CACHE_LOGIN_FAIL_COUNT);
        failCache.put("dynamic", new LoginService.LoginFailRecord(2, System.currentTimeMillis() - 6 * 60_000L));
        when(sysConfigService.getIntValue(SysConfigService.KEY_LOGIN_FAIL_LOCK_MINUTES, 15, 1, 1440))
                .thenReturn(60);
        CustomException extendedLockEx = assertThrows(CustomException.class, () -> loginService.login(rightDto));
        assertTrue(extendedLockEx.getMessage().contains("60 分钟"));

        when(sysConfigService.getIntValue(SysConfigService.KEY_LOGIN_FAIL_LOCK_MINUTES, 15, 1, 1440))
                .thenReturn(5);
        when(accountSessionEntityRepository.findAllByAccountCode("acc-dyn"))
                .thenReturn(Collections.emptyList());

        AccountVo vo = loginService.login(rightDto);
        assertNotNull(vo);
        ArgumentCaptor<AccountSessionEntity> sessionCaptor = ArgumentCaptor.forClass(AccountSessionEntity.class);
        verify(accountSessionEntityRepository).save(sessionCaptor.capture());
        AccountSessionEntity savedSession = sessionCaptor.getValue();
        assertEquals(3_600_000L, savedSession.getExpireTime().getTime() - savedSession.getLoginTime().getTime());
    }
}
