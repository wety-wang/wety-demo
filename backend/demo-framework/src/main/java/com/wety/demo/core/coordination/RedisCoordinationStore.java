package com.wety.demo.core.coordination;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Collections;

/**
 * 基于 Redis 的分布式限流与防重提交协调存储实现。
 *
 * @author wety
 */
@Component
@ConditionalOnProperty(name = "application.cache.type", havingValue = "redis")
public class RedisCoordinationStore implements CoordinationStore {

    private static final DefaultRedisScript<Long> RATE_LIMIT_SCRIPT = new DefaultRedisScript<>(
            "local current = redis.call('INCR', KEYS[1]); "
                    + "if tonumber(current) == 1 then redis.call('PEXPIRE', KEYS[1], ARGV[1]); end; "
                    + "return current;",
            Long.class
    );

    private final StringRedisTemplate stringRedisTemplate;

    @Value("${application.cache.redis-key-prefix:wety:cache:}")
    private String keyPrefix = "wety:cache:";

    public RedisCoordinationStore(StringRedisTemplate stringRedisTemplate) {
        this.stringRedisTemplate = stringRedisTemplate;
    }

    @Override
    public boolean tryAcquireLock(String key, Duration ttl) {
        Boolean acquired = stringRedisTemplate.opsForValue()
                .setIfAbsent(keyPrefix + "lock:" + key, "1", Duration.ofMillis(Math.max(ttl.toMillis(), 1L)));
        return Boolean.TRUE.equals(acquired);
    }

    @Override
    public long incrementAndGet(String key, Duration window) {
        long windowMillis = Math.max(window.toMillis(), 1000L);
        Long result = stringRedisTemplate.execute(
                RATE_LIMIT_SCRIPT,
                Collections.singletonList(keyPrefix + "ratelimit:" + key),
                String.valueOf(windowMillis)
        );
        return result != null ? result : 1L;
    }
}
