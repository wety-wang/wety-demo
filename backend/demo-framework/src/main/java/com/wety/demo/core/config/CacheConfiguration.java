package com.wety.demo.core.config;

import com.github.benmanes.caffeine.cache.Caffeine;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.caffeine.CaffeineCache;
import org.springframework.cache.support.SimpleCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.task.TaskDecorator;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.time.Duration;
import java.util.Arrays;
import java.util.Map;
import java.util.concurrent.Executor;
import java.util.concurrent.ThreadPoolExecutor;

/**
 * 缓存管理器与异步任务线程池配置。
 *
 * @author wety
 */
@Configuration
@EnableCaching
@EnableAsync
public class CacheConfiguration {

    /** 图形验证码缓存名称（TTL 5 分钟）。 */
    public static final String CACHE_CAPTCHA = "captcha";

    /** 认证会话缓存名称（TTL 30 分钟）。 */
    public static final String CACHE_AUTH_SESSION = "authSession";

    /** 登录失败计数缓存名称（TTL 15 分钟）。 */
    public static final String CACHE_LOGIN_FAIL_COUNT = "loginFailCount";

    /** 部门树缓存名称（TTL 10 分钟）。 */
    public static final String CACHE_DEPT_TREE = "deptTree";

    /** 数据字典缓存名称（TTL 30 分钟）。 */
    public static final String CACHE_SYS_DICT = "sysDict";

    /** 系统参数缓存名称（TTL 30 分钟）。 */
    public static final String CACHE_SYS_CONFIG = "sysConfig";

    /** 账号权限编码集合缓存名称（TTL 30 分钟）。 */
    public static final String CACHE_ACCOUNT_PERMISSION = "accountPermission";

    /** 单端互踢下线会话提示缓存名称（TTL 5 分钟）。 */
    public static final String CACHE_KICKED_SESSION = "kickedSession";

    /** 登录失败计数缓存容器兜底最小 TTL（分钟），实际解锁窗口由系统参数动态控制。 */
    private static final long MIN_LOGIN_FAIL_CACHE_TTL_MINUTES = 1_440L;

    /**
     * 基于 Caffeine 的多 TTL 缓存管理器（默认单机模式启用）。
     *
     * @param sessionTimeoutMillis 会话超时时间（毫秒）
     * @param lockMinutes          登录失败锁定分钟数
     * @return CacheManager 实例
     */
    @Bean
    @ConditionalOnProperty(name = "application.cache.type", havingValue = "caffeine", matchIfMissing = true)
    public CacheManager cacheManager(
            @Value("${application.authentication.session.timeoutmillis:1800000}") long sessionTimeoutMillis,
            @Value("${application.authentication.login-fail.lock-minutes:15}") long lockMinutes) {
        SimpleCacheManager cacheManager = new SimpleCacheManager();
        cacheManager.setCaches(Arrays.asList(
                buildCache(CACHE_CAPTCHA, Duration.ofMinutes(5), 10_000),
                buildCache(CACHE_AUTH_SESSION, Duration.ofMillis(Math.max(sessionTimeoutMillis, 60_000L)), 10_000),
                buildCache(CACHE_LOGIN_FAIL_COUNT, Duration.ofMinutes(Math.max(lockMinutes, MIN_LOGIN_FAIL_CACHE_TTL_MINUTES)), 10_000),
                buildCache(CACHE_DEPT_TREE, Duration.ofMinutes(10), 1_000),
                buildCache(CACHE_SYS_DICT, Duration.ofMinutes(30), 2_000),
                buildCache(CACHE_SYS_CONFIG, Duration.ofMinutes(30), 2_000),
                buildCache(CACHE_ACCOUNT_PERMISSION, Duration.ofMinutes(30), 10_000),
                buildCache(CACHE_KICKED_SESSION, Duration.ofMinutes(5), 10_000)
        ));
        return cacheManager;
    }

    /**
     * 审计日志与会话活跃时间异步执行线程池（透传 MDC traceId，支持优雅停机等待在途任务完成）。
     *
     * @return Executor
     */
    @Bean(name = "auditLogExecutor")
    public Executor auditLogExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(2);
        executor.setMaxPoolSize(8);
        executor.setQueueCapacity(500);
        executor.setThreadNamePrefix("audit-log-");
        executor.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(20);
        executor.setTaskDecorator(mdcTaskDecorator());
        executor.initialize();
        return executor;
    }

    private CaffeineCache buildCache(String name, Duration ttl, long maxSize) {
        return new CaffeineCache(name, Caffeine.newBuilder()
                .expireAfterWrite(ttl)
                .maximumSize(maxSize)
                .recordStats()
                .build());
    }

    private TaskDecorator mdcTaskDecorator() {
        return runnable -> {
            Map<String, String> contextMap = MDC.getCopyOfContextMap();
            return () -> {
                Map<String, String> previous = MDC.getCopyOfContextMap();
                try {
                    if (contextMap != null) {
                        MDC.setContextMap(contextMap);
                    } else {
                        MDC.clear();
                    }
                    runnable.run();
                } finally {
                    if (previous != null) {
                        MDC.setContextMap(previous);
                    } else {
                        MDC.clear();
                    }
                }
            };
        };
    }
}
