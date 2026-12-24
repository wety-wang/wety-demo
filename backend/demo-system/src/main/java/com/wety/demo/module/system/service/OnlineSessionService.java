package com.wety.demo.module.system.service;

import com.wety.demo.common.entity.AccountEntity;
import com.wety.demo.common.entity.AccountEntityRepository;
import com.wety.demo.common.entity.AccountSessionEntity;
import com.wety.demo.common.entity.AccountSessionEntityRepository;
import com.wety.demo.common.exception.CustomException;
import com.wety.demo.common.response.PageResult;
import com.wety.demo.core.config.CacheConfiguration;
import com.wety.demo.module.notice.service.NoticeSseBroker;
import com.wety.demo.module.system.dto.OnlineSessionPageQueryDTO;
import com.wety.demo.module.system.vo.OnlineSessionVO;
import com.wety.demo.module.user.support.AuthenticationCheckerImpl;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 在线会话管理与会话生命周期失效服务。
 *
 * @author wety
 */
@Service
@Transactional(readOnly = true)
public class OnlineSessionService {

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of("loginTime", "updateTime", "expireTime", "loginName");

    @Value("${application.authentication.session.timeoutmillis:1800000}")
    private long sessionTimeoutMillis = 1_800_000L;

    @Resource
    private AccountSessionEntityRepository accountSessionEntityRepository;

    @Resource
    private AccountEntityRepository accountEntityRepository;

    @Resource
    private CacheManager cacheManager;

    @Autowired(required = false)
    private NoticeSseBroker noticeSseBroker;

    @Autowired(required = false)
    private SysConfigService sysConfigService;

    /**
     * 分页查询当前有效在线会话。
     *
     * @param queryDTO 查询条件
     * @return 在线会话分页结果
     */
    public PageResult<OnlineSessionVO> listPageable(OnlineSessionPageQueryDTO queryDTO) {
        OnlineSessionPageQueryDTO safeQuery = queryDTO != null ? queryDTO : new OnlineSessionPageQueryDTO();
        safeQuery.setLoginName(StringUtils.trimToNull(safeQuery.getLoginName()));
        safeQuery.setUserName(StringUtils.trimToNull(safeQuery.getUserName()));
        safeQuery.setLoginIp(StringUtils.trimToNull(safeQuery.getLoginIp()));

        long timeout = getSessionTimeoutMillis();
        safeQuery.setActiveSince(new Date(System.currentTimeMillis() - timeout));
        if (safeQuery.getPageNumber() == null) {
            safeQuery.setPageNumber(1);
        }
        if (safeQuery.getPageSize() == null) {
            safeQuery.setPageSize(10);
        }

        Pageable pageable = safeQuery.getPageableWithDefault(ALLOWED_SORT_FIELDS, Sort.Order.desc("updateTime"));
        Page<AccountSessionEntity> page = accountSessionEntityRepository.findAll(safeQuery, pageable);

        // 对历史未回填 loginName / userName 的存量会话做批量补全
        Set<String> missingAccountCodes = page.getContent().stream()
                .filter(s -> StringUtils.isBlank(s.getLoginName()) || StringUtils.isBlank(s.getUserName()))
                .map(AccountSessionEntity::getAccountCode)
                .filter(StringUtils::isNotBlank)
                .collect(Collectors.toSet());
        Map<String, AccountEntity> accountMap = new HashMap<>();
        if (!missingAccountCodes.isEmpty()) {
            accountEntityRepository.findAllByCodeInAndDeleted(missingAccountCodes, 0)
                    .forEach(acc -> accountMap.put(acc.getCode(), acc));
        }

        String currentToken = resolveCurrentToken();
        List<OnlineSessionVO> records = page.getContent().stream()
                .map(entity -> {
                    AccountEntity fallbackAccount = accountMap.get(entity.getAccountCode());
                    if (fallbackAccount != null) {
                        if (StringUtils.isBlank(entity.getLoginName())) {
                            entity.setLoginName(fallbackAccount.getLoginName());
                        }
                        if (StringUtils.isBlank(entity.getUserName())) {
                            entity.setUserName(fallbackAccount.getUserName());
                        }
                    }
                    return new OnlineSessionVO(entity, currentToken);
                })
                .toList();

        return PageResult.of(page, records);
    }

    /**
     * 按会话业务编码强制下线（同时清理数据库与认证缓存）。
     *
     * @param sessionCode 会话业务编码
     */
    @Transactional(rollbackFor = Exception.class)
    public void forceLogout(String sessionCode) {
        if (StringUtils.isBlank(sessionCode)) {
            throw new CustomException("会话编码不能为空");
        }
        AccountSessionEntity session = accountSessionEntityRepository.findFirstByCode(sessionCode.trim())
                .orElseThrow(() -> new CustomException("在线会话不存在或已下线"));

        String currentToken = resolveCurrentToken();
        if (StringUtils.isNotBlank(currentToken) && currentToken.equals(session.getToken())) {
            throw new CustomException("不能强制下线当前正在使用的会话，请通过右上角退出登录");
        }

        evictSessionCache(session.getToken());
        accountSessionEntityRepository.delete(session);
        if (noticeSseBroker != null && StringUtils.isNotBlank(session.getToken())) {
            String targetToken = session.getToken();
            runAfterCommit(() -> noticeSseBroker.pushSessionInvalidated(targetToken, "您已被管理员强制下线，请重新登录！"));
        }
    }

    /**
     * 按账号业务编码立即失效全部会话（同时清理认证缓存与数据库记录）。
     *
     * @param accountCode 账号业务编码
     */
    @Transactional(rollbackFor = Exception.class)
    public void invalidateByAccountCode(String accountCode) {
        if (StringUtils.isBlank(accountCode)) {
            return;
        }
        List<AccountSessionEntity> sessions = accountSessionEntityRepository.findAllByAccountCode(accountCode);
        if (sessions != null) {
            for (AccountSessionEntity session : sessions) {
                evictSessionCache(session.getToken());
            }
        }
        accountSessionEntityRepository.deleteByAccountCode(accountCode);
        if (noticeSseBroker != null) {
            runAfterCommit(() -> noticeSseBroker.pushAccountInvalidated(accountCode, "当前账号已被禁用或会话失效，请重新登录！"));
        }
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

    /**
     * 清理已过期的在线会话记录（供定时任务调用）。
     *
     * @return 清理数量
     */
    @Transactional(rollbackFor = Exception.class)
    public int cleanExpiredSessions() {
        Date now = new Date();
        long timeout = getSessionTimeoutMillis();
        Date fallbackCutoff = new Date(now.getTime() - timeout);
        return accountSessionEntityRepository.deleteExpiredSessions(now, fallbackCutoff);
    }

    private long getSessionTimeoutMillis() {
        long fallback = Math.max(sessionTimeoutMillis, 60_000L);
        if (sysConfigService == null) {
            return fallback;
        }
        return sysConfigService.getSessionTimeoutMillis(fallback);
    }

    /**
     * 淘汰指定 Token 对应的认证缓存。
     *
     * @param token 会话 Token
     */
    public void evictSessionCache(String token) {
        if (StringUtils.isBlank(token) || cacheManager == null) {
            return;
        }
        Cache cache = cacheManager.getCache(CacheConfiguration.CACHE_AUTH_SESSION);
        if (cache != null) {
            cache.evict(token);
        }
    }

    private String resolveCurrentToken() {
        ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attrs == null) {
            return null;
        }
        HttpServletRequest request = attrs.getRequest();
        String header = request.getHeader(AuthenticationCheckerImpl.AUTHORIZATION_HEADER);
        if (StringUtils.isBlank(header)) {
            return null;
        }
        String trimmed = header.trim();
        if (trimmed.regionMatches(true, 0, "Bearer ", 0, 7)) {
            return trimmed.substring(7).trim();
        }
        return trimmed;
    }
}
