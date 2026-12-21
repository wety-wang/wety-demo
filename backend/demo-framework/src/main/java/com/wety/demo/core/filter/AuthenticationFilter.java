package com.wety.demo.core.filter;

import com.wety.demo.common.constant.GlobalReturnCodeEnum;
import com.wety.demo.common.entity.AccountEntity;
import com.wety.demo.core.authentication.AuthenticationChecker;
import com.wety.demo.core.authentication.AuthenticationTokenResolver;
import com.wety.demo.core.authentication.NoLoginCache;
import com.wety.demo.core.config.CacheConfiguration;
import com.wety.demo.core.misc.AppThreadLocal;
import jakarta.annotation.Resource;
import jakarta.servlet.FilterChain;
import jakarta.servlet.FilterConfig;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;

import java.io.IOException;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 后台管理端认证过滤器，确保受保护接口在有效登录后才可访问。
 *
 * @author wety
 */
@Component
@ConditionalOnProperty(name = "application.authentication.switch", havingValue = "true")
public class AuthenticationFilter extends AbstractFilter {

    private static final Logger log = LoggerFactory.getLogger(AuthenticationFilter.class);

    /** 默认放行的 Knife4j 4 / OpenAPI 3 文档静态资源与 Actuator 探针路径。 */
    private static final List<String> DEFAULT_DOC_EXCLUDE_URLS = Arrays.asList(
            "/doc.html",
            "/webjars/**",
            "/v3/api-docs",
            "/v3/api-docs/**",
            "/swagger-resources",
            "/swagger-resources/**",
            "/favicon.ico",
            "/actuator/health",
            "/actuator/health/**",
            "/actuator/info"
    );

    @Resource
    private AuthenticationChecker<AccountEntity> authenticationChecker;

    @Autowired(required = false)
    private CacheManager cacheManager;

    @Value("${application.authentication.exclude.urls:}")
    private String excludeUrls;

    private final AntPathMatcher pathMatcher = new AntPathMatcher();

    private final Set<String> excludeUrlSet = new HashSet<>();

    @Override
    public void init(FilterConfig filterConfig) {
        excludeUrlSet.addAll(DEFAULT_DOC_EXCLUDE_URLS);
        if (StringUtils.isNotBlank(excludeUrls)) {
            String[] excludeUrlArray = excludeUrls.split(",");
            for (String url : excludeUrlArray) {
                if (StringUtils.isNotBlank(url)) {
                    excludeUrlSet.add(url.trim());
                }
            }
        }
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest httpRequest = (HttpServletRequest) request;
        String rawPath = StringUtils.isNotBlank(httpRequest.getServletPath())
                ? httpRequest.getServletPath()
                : httpRequest.getRequestURI();
        String path = normalizePath(rawPath);

        boolean isExcluded = excludeUrlSet.stream().anyMatch(pattern -> pathMatcher.match(pattern, path));
        if (isExcluded || NoLoginCache.contains(path)) {
            chain.doFilter(request, response);
            return;
        }

        AccountEntity account = authenticationChecker.checkAuthentication(httpRequest);
        if (account == null) {
            if (isKickedSession(httpRequest)) {
                log.warn("认证失败，账号已在其他终端登录而被迫下线，path: {}", path);
                renderFailure("您的账号已在其他地方登录，请重新登录！", GlobalReturnCodeEnum.LOGIN_INVALID.getCode(), response);
                return;
            }
            log.warn("认证失败，path: {}", path);
            renderFailure(GlobalReturnCodeEnum.LOGIN_INVALID, response);
            return;
        }
        AppThreadLocal.getInstance().putCurrentAccount(account);
        chain.doFilter(request, response);
    }

    private boolean isKickedSession(HttpServletRequest request) {
        if (cacheManager == null) {
            return false;
        }
        String token = AuthenticationTokenResolver.resolveToken(request);
        if (StringUtils.isBlank(token)) {
            return false;
        }
        Cache kickedCache = cacheManager.getCache(CacheConfiguration.CACHE_KICKED_SESSION);
        if (kickedCache == null) {
            return false;
        }
        String marker = kickedCache.get(token, String.class);
        if (StringUtils.isNotBlank(marker)) {
            kickedCache.evict(token);
            return true;
        }
        return false;
    }

    private String normalizePath(String servletPath) {
        if (StringUtils.isBlank(servletPath)) {
            return "/";
        }
        String normalized = servletPath.replaceAll("/+", "/");
        if (normalized.length() > 1 && normalized.endsWith("/")) {
            return normalized.substring(0, normalized.length() - 1);
        }
        return normalized;
    }
}
