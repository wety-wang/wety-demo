package com.wety.demo.module.user.support;

import com.wety.demo.common.constant.GlobalConst;
import com.wety.demo.common.entity.AccountEntity;
import com.wety.demo.common.entity.AccountEntityRepository;
import com.wety.demo.common.entity.AccountSessionEntity;
import com.wety.demo.common.entity.AccountSessionEntityRepository;
import com.wety.demo.core.authentication.AuthenticationChecker;
import com.wety.demo.core.config.CacheConfiguration;
import com.wety.demo.module.auditlog.service.LoginLogService;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.stereotype.Service;

import java.io.Serializable;
import java.util.Date;
import java.util.Optional;

/**
 * 基于 Bearer Token 与本地会话缓存的认证校验实现。
 *
 * <p>优先从 Caffeine {@code authSession} 缓存读取已认证账号，未命中时回源数据库校验；
 * 会话续期采用节流策略（默认 5 分钟写入一次），避免每次请求触发高频数据库写操作。</p>
 *
 * @author wety
 */
@Service
public class AuthenticationCheckerImpl implements AuthenticationChecker<AccountEntity> {

    private static final Logger log = LoggerFactory.getLogger(AuthenticationCheckerImpl.class);

    public static final String AUTHORIZATION_HEADER = "Authorization";
    private static final String BEARER_PREFIX = "Bearer ";

    @Value("${application.authentication.session.timeoutmillis:1800000}")
    private Long loginSessionTimeoutMillis = 1_800_000L;

    @Value("${application.authentication.session.refresh-interval-millis:300000}")
    private Long refreshIntervalMillis = 300_000L;

    @Resource
    private AccountEntityRepository accountEntityRepository;

    @Resource
    private AccountSessionEntityRepository accountSessionRepository;

    @Resource
    private LoginLogService loginLogService;

    @Resource
    private CacheManager cacheManager;

    @Override
    public AccountEntity checkAuthentication(HttpServletRequest request) {
        String token = extractToken(request);
        if (StringUtils.isBlank(token)) {
            return null;
        }

        long now = System.currentTimeMillis();
        Cache sessionCache = cacheManager != null ? cacheManager.getCache(CacheConfiguration.CACHE_AUTH_SESSION) : null;
        CachedAuthSession cached = sessionCache != null ? sessionCache.get(token, CachedAuthSession.class) : null;
        if (cached != null) {
            if (isSessionExpired(cached.getLastUpdateTimeMillis(), now)) {
                sessionCache.evict(token);
                log.warn("认证失败，缓存会话已超时: {}", cached.getAccount().getLoginName());
                return null;
            }
            if (!isAccountActive(cached.getAccount())) {
                sessionCache.evict(token);
                return null;
            }
            refreshSessionIfNeeded(cached, sessionCache, now);
            return cached.getAccount();
        }

        Optional<AccountSessionEntity> sessionOptional = accountSessionRepository.findFirstByTokenOrderByIdDesc(token);
        if (sessionOptional.isEmpty()) {
            log.debug("认证失败，Session 不存在，path: {}", request.getServletPath());
            return null;
        }
        AccountSessionEntity sessionEntity = sessionOptional.get();
        long updateMillis = sessionEntity.getUpdateTime() != null ? sessionEntity.getUpdateTime().getTime() : 0L;
        if (updateMillis > 0 && isSessionExpired(updateMillis, now)) {
            log.warn("会话超时，accountCode: {}", sessionEntity.getAccountCode());
            return null;
        }

        Optional<AccountEntity> accountOptional = accountEntityRepository
                .findByCodeAndDeleted(sessionEntity.getAccountCode(), GlobalConst.NOT);
        if (accountOptional.isEmpty()) {
            log.warn("认证失败，账号不存在或已删除，accountCode: {}", sessionEntity.getAccountCode());
            return null;
        }
        AccountEntity accountEntity = accountOptional.get();
        if (!isAccountActive(accountEntity)) {
            log.warn("认证失败，账号已被禁用: {}", accountEntity.getLoginName());
            return null;
        }

        long baseUpdateMillis = updateMillis > 0 ? updateMillis : now;
        CachedAuthSession newCached = new CachedAuthSession(accountEntity, token, baseUpdateMillis);
        if (sessionCache != null) {
            sessionCache.put(token, newCached);
        }
        refreshSessionIfNeeded(newCached, sessionCache, now);
        return accountEntity;
    }

    /**
     * 从 {@code Authorization} 请求头提取 Token（兼容 {@code Bearer <token>} 与裸 Token）。
     *
     * @param request HTTP 请求
     * @return 提取到的 Token，缺失时返回 null
     */
    public static String resolveToken(HttpServletRequest request) {
        if (request == null) {
            return null;
        }
        String header = request.getHeader(AUTHORIZATION_HEADER);
        if (StringUtils.isBlank(header)) {
            return null;
        }
        String trimmed = header.trim();
        if (trimmed.length() > BEARER_PREFIX.length()
                && trimmed.regionMatches(true, 0, BEARER_PREFIX, 0, BEARER_PREFIX.length())) {
            String token = trimmed.substring(BEARER_PREFIX.length()).trim();
            return StringUtils.isBlank(token) ? null : token;
        }
        return trimmed;
    }

    /**
     * 从 {@code Authorization} 请求头提取 Token（兼容 {@code Bearer <token>} 与裸 Token）。
     *
     * @param request HTTP 请求
     * @return 提取到的 Token，缺失时返回 null
     */
    String extractToken(HttpServletRequest request) {
        return resolveToken(request);
    }

    private boolean isSessionExpired(long lastUpdateTimeMillis, long now) {
        return loginSessionTimeoutMillis != null && (now - lastUpdateTimeMillis) > loginSessionTimeoutMillis;
    }

    private boolean isAccountActive(AccountEntity account) {
        return account != null
                && !GlobalConst.YESI.equals(account.getDeleted())
                && !GlobalConst.DATA_STATUS_YES.equals(account.getDisabled());
    }

    /**
     * 节流刷新会话活跃时间：仅当距上次刷新超过 {@code refreshIntervalMillis} 时才写库并异步刷新登录审计日志。
     */
    private void refreshSessionIfNeeded(CachedAuthSession cached, Cache sessionCache, long now) {
        long interval = refreshIntervalMillis != null ? refreshIntervalMillis : 300_000L;
        if (now - cached.getLastUpdateTimeMillis() < interval) {
            return;
        }
        cached.setLastUpdateTimeMillis(now);
        if (sessionCache != null) {
            sessionCache.put(cached.getToken(), cached);
        }
        try {
            long timeout = loginSessionTimeoutMillis != null ? Math.max(loginSessionTimeoutMillis, 60_000L) : 1_800_000L;
            accountSessionRepository.findFirstByTokenOrderByIdDesc(cached.getToken()).ifPresent(session -> {
                session.setUpdateTime(new Date(now));
                session.setExpireTime(new Date(now + timeout));
                accountSessionRepository.save(session);
            });
        } catch (Exception ex) {
            log.warn("会话续期更新数据库失败，accountCode: {}", cached.getAccount().getCode(), ex);
        }
        if (loginLogService != null) {
            try {
                loginLogService.updateLastOperationTimeAsync(cached.getAccount().getCode());
            } catch (Exception ex) {
                log.warn("异步更新最后操作时间失败，accountCode: {}", cached.getAccount().getCode(), ex);
            }
        }
    }

    /**
     * 缓存在 {@code authSession} 中的认证会话条目。
     */
    public static class CachedAuthSession implements Serializable {

        private static final long serialVersionUID = 1L;

        private AccountEntity account;
        private String token;
        private volatile long lastUpdateTimeMillis;

        public CachedAuthSession() {
        }

        public CachedAuthSession(AccountEntity account, String token, long lastUpdateTimeMillis) {
            this.account = account;
            this.token = token;
            this.lastUpdateTimeMillis = lastUpdateTimeMillis;
        }

        public AccountEntity getAccount() {
            return account;
        }

        public void setAccount(AccountEntity account) {
            this.account = account;
        }

        public String getToken() {
            return token;
        }

        public void setToken(String token) {
            this.token = token;
        }

        public long getLastUpdateTimeMillis() {
            return lastUpdateTimeMillis;
        }

        public void setLastUpdateTimeMillis(long lastUpdateTimeMillis) {
            this.lastUpdateTimeMillis = lastUpdateTimeMillis;
        }
    }
}
