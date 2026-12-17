package com.wety.demo.core.coordination;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

/**
 * 基于单机 Caffeine 的限流与防重提交协调存储实现。
 *
 * @author wety
 */
@Component
@ConditionalOnProperty(name = "application.cache.type", havingValue = "caffeine", matchIfMissing = true)
public class CaffeineCoordinationStore implements CoordinationStore {

    private final Cache<String, Long> lockCache = Caffeine.newBuilder()
            .maximumSize(50_000)
            .expireAfterWrite(Duration.ofMinutes(10))
            .build();

    private final Cache<String, WindowCounter> rateLimitCache = Caffeine.newBuilder()
            .maximumSize(50_000)
            .expireAfterWrite(Duration.ofHours(1))
            .build();

    @Override
    public boolean tryAcquireLock(String key, Duration ttl) {
        long now = System.currentTimeMillis();
        long expireAt = now + Math.max(ttl.toMillis(), 1L);
        AtomicBoolean acquired = new AtomicBoolean(false);
        lockCache.asMap().compute(key, (k, existingExpireAt) -> {
            if (existingExpireAt == null || existingExpireAt <= now) {
                acquired.set(true);
                return expireAt;
            }
            return existingExpireAt;
        });
        return acquired.get();
    }

    @Override
    public long incrementAndGet(String key, Duration window) {
        long now = System.currentTimeMillis();
        long windowMillis = Math.max(window.toMillis(), 1000L);
        WindowCounter counter = rateLimitCache.asMap().compute(key, (k, existing) -> {
            if (existing == null || existing.expireAt <= now) {
                return new WindowCounter(now + windowMillis);
            }
            return existing;
        });
        return counter.count.incrementAndGet();
    }

    private static final class WindowCounter {
        private final long expireAt;
        private final AtomicLong count = new AtomicLong(0);

        private WindowCounter(long expireAt) {
            this.expireAt = expireAt;
        }
    }
}
