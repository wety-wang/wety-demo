package com.wety.demo.module.common.service;

import cn.hutool.http.useragent.UserAgent;
import cn.hutool.http.useragent.UserAgentUtil;
import com.wety.demo.common.constant.GlobalConst;
import com.wety.demo.common.entity.AccountEntity;
import com.wety.demo.common.entity.AccountEntityRepository;
import com.wety.demo.common.entity.AccountSessionEntity;
import com.wety.demo.common.entity.AccountSessionEntityRepository;
import com.wety.demo.common.entity.DeptEntity;
import com.wety.demo.common.entity.DeptEntityRepository;
import com.wety.demo.common.exception.CustomException;
import com.wety.demo.common.util.HttpServletRequestUtil;
import com.wety.demo.common.util.SM2Utils;
import com.wety.demo.common.util.UUIDGenerator;
import com.wety.demo.common.util.VerifyCodeUtil;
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
import com.wety.demo.module.user.support.AuthenticationCheckerImpl;
import com.wety.demo.module.user.vo.AccountDetailVO;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.io.Serializable;
import java.util.Base64;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * 登录、登出、改密与无状态验证码服务。
 *
 * @author wety
 */
@Service
public class LoginService {

    private static final Logger log = LoggerFactory.getLogger(LoginService.class);

    private static final int PASSWORD_MIN_LENGTH = 6;
    private static final int PASSWORD_MAX_LENGTH = 32;

    @Value("${application.authentication.login-fail.max-attempts:5}")
    private int maxLoginFailAttempts = 5;

    @Value("${application.authentication.login-fail.lock-minutes:15}")
    private int loginFailLockMinutes = 15;

    @Value("${application.authentication.session.timeoutmillis:1800000}")
    private long sessionTimeoutMillis = 1_800_000L;

    @Value("${application.authentication.session.allow-concurrent:false}")
    private boolean allowConcurrentSession = false;

    @Resource
    private AccountSessionEntityRepository accountSessionEntityRepository;

    @Resource
    private AccountEntityRepository accountEntityRepository;

    @Resource
    private LoginLogService loginLogService;

    @Resource
    private DeptEntityRepository deptEntityRepository;

    @Resource
    private CacheManager cacheManager;

    @Resource
    private PasswordEncoder passwordEncoder;

    @Resource
    private SysConfigService sysConfigService;

    @Resource
    private UserService userService;

    @Autowired(required = false)
    private NoticeSseBroker noticeSseBroker;

    /**
     * 账号登录（校验无状态验证码、失败次数锁定、SM2 解密与 BCrypt 密码校验）。
     *
     * @param loginDTO 登录请求参数
     * @return 登录成功后的账号与 Token 信息
     */
    @Transactional(rollbackFor = Exception.class, propagation = Propagation.REQUIRED)
    public AccountVo login(LoginDTO loginDTO) {
        if (loginDTO == null
                || StringUtils.isBlank(loginDTO.getLoginName())
                || StringUtils.isBlank(loginDTO.getPassword())) {
            throw new CustomException("登录参数不完整，请重新确认", 400);
        }

        String loginName = loginDTO.getLoginName().trim();
        // 0. 校验客户端 IP 黑白名单规则（黑名单优先拒绝，白名单非空时须命中）
        assertClientIpAllowed(loginName);

        // 1. 按系统参数开关决定是否校验单次有效无状态图形验证码
        if (isCaptchaEnabled()) {
            if (StringUtils.isBlank(loginDTO.getCheckCode())
                    || StringUtils.isBlank(loginDTO.getCaptchaKey())) {
                throw new CustomException("验证码不能为空", 400);
            }
            checkImage(loginDTO.getCaptchaKey(), loginDTO.getCheckCode());
        }

        // 2. 登录失败次数锁定检查（动态读取系统参数中的最大尝试次数与锁定时长）
        String failKey = normalizeFailKey(loginName);
        int maxAttempts = getMaxLoginFailAttempts();
        int lockMinutes = getLoginFailLockMinutes();
        if (getLoginFailCount(failKey, lockMinutes) >= maxAttempts) {
            throw new CustomException("连续登录失败次数过多，账号已锁定 " + lockMinutes + " 分钟，请稍后再试", 400);
        }

        // 3. 校验账号与密码
        AccountEntity accountEntity = authenticateAccount(loginName, loginDTO.getPassword(), failKey, lockMinutes);

        // 4. 登录成功，清理失败计数并生成会话
        clearLoginFailCount(failKey);
        loginLogService.addAuditLog(loginName, accountEntity, true);

        String token = UUIDGenerator.generateSecureToken();
        saveAccountSession(accountEntity, token);

        AccountVo accountVo = new AccountVo(accountEntity, token);
        if (StringUtils.isNotBlank(accountEntity.getPrimaryDeptCode())) {
            deptEntityRepository.findByCodeAndDeleted(accountEntity.getPrimaryDeptCode(), GlobalConst.NOT)
                    .map(DeptEntity::getName)
                    .ifPresent(accountVo::setPrimaryDeptName);
        }
        return accountVo;
    }

    /**
     * 校验当前请求客户端 IP 是否被允许登录（黑名单优先拒绝，白名单配置非空时必须命中）。
     */
    private void assertClientIpAllowed(String loginName) {
        if (sysConfigService == null) {
            return;
        }
        String clientIp = AppThreadLocal.getInstance().getClientIp();
        if (StringUtils.isBlank(clientIp)) {
            return;
        }
        List<String> blacklist = HttpServletRequestUtil.parseIpRules(
                sysConfigService.getStringValue(SysConfigService.KEY_SECURITY_IP_BLACKLIST, ""));
        if (!blacklist.isEmpty() && HttpServletRequestUtil.matchesAnyRule(clientIp, blacklist)) {
            loginLogService.addAuditLog(loginName, null, "客户端IP已被列入黑名单，禁止登录", GlobalConst.FAIL);
            throw new CustomException("当前 IP 已被列入登录黑名单，禁止登录", 403);
        }
        List<String> whitelist = HttpServletRequestUtil.parseIpRules(
                sysConfigService.getStringValue(SysConfigService.KEY_SECURITY_IP_WHITELIST, ""));
        if (!whitelist.isEmpty() && !HttpServletRequestUtil.matchesAnyRule(clientIp, whitelist)) {
            loginLogService.addAuditLog(loginName, null, "客户端IP不在登录白名单内，禁止登录", GlobalConst.FAIL);
            throw new CustomException("当前 IP 不在登录白名单内，禁止登录", 403);
        }
    }

    private AccountEntity authenticateAccount(String loginName,
                                             String encryptedPassword,
                                             String failKey,
                                             int lockMinutes) {
        Optional<AccountEntity> accountEntityOptional = accountEntityRepository
                .findByLoginNameAndDeleted(loginName, GlobalConst.NOT);
        if (accountEntityOptional.isEmpty()) {
            incrementLoginFailCount(failKey, lockMinutes);
            loginLogService.addAuditLog(loginName, null, false);
            throw new CustomException("账号或密码错误", 400);
        }

        AccountEntity accountEntity = accountEntityOptional.get();
        if (GlobalConst.DATA_STATUS_YES.equals(accountEntity.getDisabled())) {
            loginLogService.addAuditLog(loginName, accountEntity, "账号已被禁用", GlobalConst.FAIL);
            throw new CustomException("该账号已被禁用，请联系管理员", 400);
        }

        String rawPassword;
        try {
            rawPassword = SM2Utils.decrypt(encryptedPassword);
        } catch (Exception ex) {
            log.warn("登录密码 SM2 解密失败，loginName: {}", loginName);
            incrementLoginFailCount(failKey, lockMinutes);
            loginLogService.addAuditLog(loginName, accountEntity, false);
            throw new CustomException("账号或密码错误", 400);
        }

        PasswordEncoder encoder = getPasswordEncoder();
        if (StringUtils.isBlank(accountEntity.getPassword())
                || !encoder.matches(rawPassword, accountEntity.getPassword())) {
            incrementLoginFailCount(failKey, lockMinutes);
            loginLogService.addAuditLog(loginName, accountEntity, false);
            throw new CustomException("账号或密码错误", 400);
        }
        return accountEntity;
    }

    private void saveAccountSession(AccountEntity accountEntity, String token) {
        if (!isAllowConcurrentSession()) {
            // 单端登录模式：淘汰同账号已有会话缓存、标记互踢提示并清理旧会话记录，提交后实时推送踢线事件
            List<AccountSessionEntity> existingSessions = accountSessionEntityRepository
                    .findAllByAccountCode(accountEntity.getCode());
            if (existingSessions != null && !existingSessions.isEmpty()) {
                List<String> kickedTokens = existingSessions.stream()
                        .map(AccountSessionEntity::getToken)
                        .filter(StringUtils::isNotBlank)
                        .toList();
                for (String kickedToken : kickedTokens) {
                    evictAuthSessionCache(kickedToken);
                    markKickedSession(kickedToken);
                }
                pushKickedTokensAfterCommit(kickedTokens, "您的账号已在其他地方登录，请重新登录！");
            }
            accountSessionEntityRepository.deleteByAccountCode(accountEntity.getCode());
            accountSessionEntityRepository.flush();
        }

        AccountSessionEntity accountSessionEntity = new AccountSessionEntity();
        accountSessionEntity.setAccountCode(accountEntity.getCode());
        Date now = new Date();
        long timeout = getSessionTimeoutMillis();
        accountSessionEntity.setCode(UUIDGenerator.generatorUUID());
        accountSessionEntity.setLoginName(accountEntity.getLoginName());
        accountSessionEntity.setUserName(accountEntity.getUserName());
        accountSessionEntity.setToken(token);
        accountSessionEntity.setLoginIp(AppThreadLocal.getInstance().getClientIp());
        populateUserAgentInfo(accountSessionEntity);
        accountSessionEntity.setLoginTime(now);
        accountSessionEntity.setExpireTime(new Date(now.getTime() + timeout));
        accountSessionEntity.setCreateTime(now);
        accountSessionEntity.setUpdateTime(now);
        accountSessionEntityRepository.save(accountSessionEntity);
    }

    private void populateUserAgentInfo(AccountSessionEntity sessionEntity) {
        ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attrs == null) {
            return;
        }
        HttpServletRequest request = attrs.getRequest();
        String uaHeader = request.getHeader("User-Agent");
        if (StringUtils.isBlank(uaHeader)) {
            return;
        }
        try {
            UserAgent ua = UserAgentUtil.parse(uaHeader);
            if (ua != null) {
                if (ua.getBrowser() != null) {
                    sessionEntity.setBrowser(StringUtils.abbreviate(ua.getBrowser().getName(), 100));
                }
                if (ua.getOs() != null) {
                    sessionEntity.setOs(StringUtils.abbreviate(ua.getOs().getName(), 100));
                }
            }
        } catch (Exception ex) {
            log.debug("解析登录 User-Agent 失败", ex);
        }
    }

    /**
     * 退出当前登录端并清理对应会话与缓存（多端并发登录时仅退出当前 Token 所属端）。
     */
    @Transactional(rollbackFor = Exception.class)
    public void logout() {
        AccountEntity accountEntity = AppThreadLocal.getInstance().getCurrentAccount();
        if (accountEntity == null) {
            return;
        }
        log.info("{} 退出登录", accountEntity.getUserName());
        String currentToken = resolveCurrentRequestToken();
        if (StringUtils.isNotBlank(currentToken)) {
            accountSessionEntityRepository.findFirstByTokenOrderByIdDesc(currentToken)
                    .ifPresent(session -> {
                        evictAuthSessionCache(session.getToken());
                        accountSessionEntityRepository.delete(session);
                    });
            evictAuthSessionCache(currentToken);
        } else {
            invalidateAllSessionsByAccountCode(accountEntity.getCode());
        }
        loginLogService.updateLogoutTime();
    }

    /**
     * 修改当前登录账号密码并强制下线该账号全部在线会话。
     *
     * @param editPasswordDTO 修改密码参数
     */
    @Transactional(rollbackFor = Exception.class)
    public void editPassword(EditPasswordDTO editPasswordDTO) {
        if (editPasswordDTO == null
                || StringUtils.isBlank(editPasswordDTO.getCurrentPassword())
                || StringUtils.isBlank(editPasswordDTO.getNewPassword())) {
            throw new CustomException("密码参数不能为空", 400);
        }
        AccountEntity currentAccount = AppThreadLocal.getInstance().getCurrentAccount();
        if (currentAccount == null) {
            throw new CustomException("当前登录状态无效", 401);
        }
        AccountEntity accountEntity = accountEntityRepository
                .findByCodeAndDeleted(currentAccount.getCode(), GlobalConst.NOT)
                .orElseThrow(() -> new CustomException("账号不存在或已删除", 400));

        String currentRawPassword;
        String newRawPassword;
        try {
            currentRawPassword = SM2Utils.decrypt(editPasswordDTO.getCurrentPassword());
            newRawPassword = SM2Utils.decrypt(editPasswordDTO.getNewPassword());
        } catch (Exception ex) {
            throw new CustomException("密码格式不正确，请重新输入", 400);
        }

        PasswordEncoder encoder = getPasswordEncoder();
        boolean currentPasswordOk = StringUtils.isNotBlank(accountEntity.getPassword())
                && encoder.matches(currentRawPassword, accountEntity.getPassword());
        if (!currentPasswordOk) {
            throw new CustomException("原密码不正确，请重新输入！", 400);
        }

        int minLength = getPasswordMinLength();
        if (StringUtils.isBlank(newRawPassword)
                || newRawPassword.length() < minLength
                || newRawPassword.length() > PASSWORD_MAX_LENGTH) {
            throw new CustomException("新密码长度必须在" + minLength + "到" + PASSWORD_MAX_LENGTH + "位之间", 400);
        }
        if (currentRawPassword.equals(newRawPassword)) {
            throw new CustomException("新密码不能与原密码相同", 400);
        }

        String newHash = encoder.encode(newRawPassword);
        accountEntityRepository.updatePasswordByCode(newHash, accountEntity.getCode());
        invalidateAllSessionsByAccountCode(accountEntity.getCode());
        loginLogService.updateLogoutTime();
    }

    /**
     * 修改当前登录账号个人基本信息，并同步刷新当前线程上下文与全部在线会话缓存。
     *
     * @param dto 个人基本信息修改参数
     * @return 更新后的当前账号详情
     */
    @Transactional(rollbackFor = Exception.class)
    public AccountDetailVO updateProfile(UpdateProfileDTO dto) {
        if (dto == null || StringUtils.isBlank(dto.getUserName())) {
            throw new CustomException("用户姓名不能为空", 400);
        }
        AccountEntity currentAccount = AppThreadLocal.getInstance().getCurrentAccount();
        if (currentAccount == null || StringUtils.isBlank(currentAccount.getCode())) {
            throw new CustomException("当前登录状态无效", 401);
        }

        AccountEntity accountEntity = accountEntityRepository
                .findByCodeAndDeleted(currentAccount.getCode(), GlobalConst.NOT)
                .orElseThrow(() -> new CustomException("账号不存在或已删除", 400));

        accountEntity.setUserName(dto.getUserName().trim());
        accountEntity.setEmail(StringUtils.trimToNull(dto.getEmail()));
        accountEntity.setPhoneNumber(StringUtils.trimToNull(dto.getPhoneNumber()));
        accountEntity.setUpdateTime(new Date());

        AccountEntity saved = accountEntityRepository.save(accountEntity);
        AccountEntity refreshed = saved != null ? saved : accountEntity;

        // 同步刷新线程上下文并淘汰全部在线端的 authSession 缓存条目，避免后续 /queryAccount 命中旧账号快照
        AppThreadLocal.getInstance().putCurrentAccount(refreshed);
        List<AccountSessionEntity> activeSessions = accountSessionEntityRepository
                .findAllByAccountCode(refreshed.getCode());
        if (activeSessions != null) {
            for (AccountSessionEntity session : activeSessions) {
                evictAuthSessionCache(session.getToken());
            }
        }

        if (userService != null) {
            return userService.queryAccount();
        }
        AccountDetailVO detailVO = new AccountDetailVO(refreshed);
        if (StringUtils.isNotBlank(refreshed.getPrimaryDeptCode())) {
            deptEntityRepository.findByCodeAndDeleted(refreshed.getPrimaryDeptCode(), GlobalConst.NOT)
                    .map(DeptEntity::getName)
                    .ifPresent(detailVO::setPrimaryDeptName);
        }
        return detailVO;
    }

    /**
     * 生成无状态图形验证码（JSON 返回 captchaKey 与 Base64 图片）。
     *
     * @return 验证码信息
     */
    public CaptchaVO generateCaptcha() {
        String code = VerifyCodeUtil.getRandomCode(4);
        String captchaKey = UUIDGenerator.generateSecureToken();
        try (ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
            VerifyCodeUtil.outputImage(125, 50, outputStream, code, false);
            String imageBase64 = "data:image/jpeg;base64,"
                    + Base64.getEncoder().encodeToString(outputStream.toByteArray());
            putCaptchaCache(captchaKey, code);
            return new CaptchaVO(captchaKey, imageBase64);
        } catch (Exception e) {
            log.error("图片验证码生成失败", e);
            throw new CustomException("图片验证码生成失败", 500);
        }
    }

    /**
     * 兼容旧版图片流验证码接口：将 captchaKey 写入响应头 {@code X-Captcha-Key} 并存入缓存。
     *
     * @param res HTTP 响应
     */
    public void getVerifyImage(HttpServletResponse res) {
        String code = VerifyCodeUtil.getRandomCode(4);
        String captchaKey = UUIDGenerator.generateSecureToken();
        try {
            putCaptchaCache(captchaKey, code);
            res.setContentType("image/jpeg");
            res.setHeader("Cache-Control", "no-store, no-cache");
            res.setHeader("X-Captcha-Key", captchaKey);
            res.setHeader("Access-Control-Expose-Headers", "X-Captcha-Key");
            VerifyCodeUtil.outputImage(125, 50, res.getOutputStream(), code, false);
            res.flushBuffer();
        } catch (Exception e) {
            log.error("图片验证码生成失败", e);
            throw new CustomException("图片验证码生成失败", 500);
        }
    }

    /**
     * 按 {@code captchaKey} 校验图形验证码（单次有效，读取后立即失效）。
     *
     * @param captchaKey 验证码标识
     * @param checkCode  用户输入的验证码
     */
    public void checkImage(String captchaKey, String checkCode) {
        Cache captchaCache = getCache(CacheConfiguration.CACHE_CAPTCHA);
        String cachedCode = null;
        if (captchaCache != null && StringUtils.isNotBlank(captchaKey)) {
            cachedCode = captchaCache.get(captchaKey, String.class);
            captchaCache.evict(captchaKey);
        }
        if (StringUtils.isBlank(cachedCode) || !cachedCode.equalsIgnoreCase(StringUtils.trimToEmpty(checkCode))) {
            throw new CustomException("验证码输入错误或已过期", 400);
        }
    }

    private void putCaptchaCache(String captchaKey, String code) {
        Cache captchaCache = getCache(CacheConfiguration.CACHE_CAPTCHA);
        if (captchaCache == null) {
            throw new CustomException("验证码缓存未初始化", 500);
        }
        captchaCache.put(captchaKey, code);
    }

    private int getLoginFailCount(String failKey, int lockMinutes) {
        Cache failCache = getCache(CacheConfiguration.CACHE_LOGIN_FAIL_COUNT);
        if (failCache == null) {
            return 0;
        }
        LoginFailRecord record = failCache.get(failKey, LoginFailRecord.class);
        if (record == null) {
            return 0;
        }
        long lockWindowMillis = Math.max(lockMinutes, 1) * 60_000L;
        if (System.currentTimeMillis() - record.getLastFailTimeMillis() >= lockWindowMillis) {
            failCache.evict(failKey);
            return 0;
        }
        return record.getCount();
    }

    private void incrementLoginFailCount(String failKey, int lockMinutes) {
        Cache failCache = getCache(CacheConfiguration.CACHE_LOGIN_FAIL_COUNT);
        if (failCache == null) {
            return;
        }
        int current = getLoginFailCount(failKey, lockMinutes);
        failCache.put(failKey, new LoginFailRecord(current + 1, System.currentTimeMillis()));
    }

    private void clearLoginFailCount(String failKey) {
        Cache failCache = getCache(CacheConfiguration.CACHE_LOGIN_FAIL_COUNT);
        if (failCache != null) {
            failCache.evict(failKey);
        }
    }

    private void evictAuthSessionCache(String token) {
        if (StringUtils.isBlank(token)) {
            return;
        }
        Cache sessionCache = getCache(CacheConfiguration.CACHE_AUTH_SESSION);
        if (sessionCache != null) {
            sessionCache.evict(token);
        }
    }

    private void markKickedSession(String token) {
        if (StringUtils.isBlank(token)) {
            return;
        }
        Cache kickedCache = getCache(CacheConfiguration.CACHE_KICKED_SESSION);
        if (kickedCache != null) {
            kickedCache.put(token, "1");
        }
    }

    private void invalidateAllSessionsByAccountCode(String accountCode) {
        if (StringUtils.isBlank(accountCode)) {
            return;
        }
        List<AccountSessionEntity> sessions = accountSessionEntityRepository.findAllByAccountCode(accountCode);
        if (sessions != null) {
            for (AccountSessionEntity session : sessions) {
                evictAuthSessionCache(session.getToken());
            }
        }
        accountSessionEntityRepository.deleteByAccountCode(accountCode);
        pushAccountInvalidatedAfterCommit(accountCode, "当前账号会话已失效，请重新登录！");
    }

    private void pushKickedTokensAfterCommit(List<String> tokens, String reason) {
        if (noticeSseBroker == null || tokens == null || tokens.isEmpty()) {
            return;
        }
        runAfterCommit(() -> {
            for (String token : tokens) {
                noticeSseBroker.pushSessionInvalidated(token, reason);
            }
        });
    }

    private void pushAccountInvalidatedAfterCommit(String accountCode, String reason) {
        if (noticeSseBroker == null || StringUtils.isBlank(accountCode)) {
            return;
        }
        runAfterCommit(() -> noticeSseBroker.pushAccountInvalidated(accountCode, reason));
    }

    private void runAfterCommit(Runnable action) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    action.run();
                }
            });
            return;
        }
        action.run();
    }

    private String resolveCurrentRequestToken() {
        ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attrs == null) {
            return null;
        }
        return AuthenticationCheckerImpl.resolveToken(attrs.getRequest());
    }

    private Cache getCache(String cacheName) {
        return cacheManager != null ? cacheManager.getCache(cacheName) : null;
    }

    private String normalizeFailKey(String loginName) {
        return StringUtils.trimToEmpty(loginName).toLowerCase(Locale.ROOT);
    }

    private PasswordEncoder getPasswordEncoder() {
        return passwordEncoder != null ? passwordEncoder : new BCryptPasswordEncoder();
    }

    private boolean isCaptchaEnabled() {
        if (sysConfigService == null) {
            return true;
        }
        return sysConfigService.getBooleanValue(SysConfigService.KEY_LOGIN_CAPTCHA_ENABLED, true);
    }

    private int getPasswordMinLength() {
        if (sysConfigService == null) {
            return PASSWORD_MIN_LENGTH;
        }
        return sysConfigService.getIntValue(
                SysConfigService.KEY_PASSWORD_MIN_LENGTH,
                PASSWORD_MIN_LENGTH,
                PASSWORD_MIN_LENGTH,
                PASSWORD_MAX_LENGTH
        );
    }

    private int getMaxLoginFailAttempts() {
        int fallback = Math.max(SysConfigService.MIN_LOGIN_FAIL_ATTEMPTS, maxLoginFailAttempts);
        if (sysConfigService == null) {
            return fallback;
        }
        return sysConfigService.getIntValue(
                SysConfigService.KEY_LOGIN_FAIL_MAX_ATTEMPTS,
                fallback,
                SysConfigService.MIN_LOGIN_FAIL_ATTEMPTS,
                SysConfigService.MAX_LOGIN_FAIL_ATTEMPTS
        );
    }

    private int getLoginFailLockMinutes() {
        int fallback = Math.max(SysConfigService.MIN_LOGIN_FAIL_LOCK_MINUTES, loginFailLockMinutes);
        if (sysConfigService == null) {
            return fallback;
        }
        return sysConfigService.getIntValue(
                SysConfigService.KEY_LOGIN_FAIL_LOCK_MINUTES,
                fallback,
                SysConfigService.MIN_LOGIN_FAIL_LOCK_MINUTES,
                SysConfigService.MAX_LOGIN_FAIL_LOCK_MINUTES
        );
    }

    private long getSessionTimeoutMillis() {
        if (sysConfigService == null) {
            return Math.max(sessionTimeoutMillis, 60_000L);
        }
        return sysConfigService.getSessionTimeoutMillis(sessionTimeoutMillis);
    }

    private boolean isAllowConcurrentSession() {
        if (sysConfigService == null) {
            return allowConcurrentSession;
        }
        return sysConfigService.getBooleanValue(
                SysConfigService.KEY_SESSION_ALLOW_CONCURRENT,
                allowConcurrentSession
        );
    }

    /**
     * 登录失败计数缓存条目，记录连续失败次数与最近一次失败时间戳以支持动态锁定时长。
     */
    public static class LoginFailRecord implements Serializable {

        private static final long serialVersionUID = 1L;

        private int count;
        private long lastFailTimeMillis;

        public LoginFailRecord() {
        }

        public LoginFailRecord(int count, long lastFailTimeMillis) {
            this.count = count;
            this.lastFailTimeMillis = lastFailTimeMillis;
        }

        public int getCount() {
            return count;
        }

        public void setCount(int count) {
            this.count = count;
        }

        public long getLastFailTimeMillis() {
            return lastFailTimeMillis;
        }

        public void setLastFailTimeMillis(long lastFailTimeMillis) {
            this.lastFailTimeMillis = lastFailTimeMillis;
        }
    }
}
