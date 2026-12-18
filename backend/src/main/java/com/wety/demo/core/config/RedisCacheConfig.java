package com.wety.demo.core.config;

import com.fasterxml.jackson.annotation.JsonTypeInfo;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.jsontype.impl.LaissezFaireSubTypeValidator;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.cache.CacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import org.springframework.data.redis.serializer.StringRedisSerializer;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

/**
 * Redis 分布式缓存管理器配置（当 {@code application.cache.type=redis} 时启用）。
 *
 * @author wety
 */
@Configuration
@ConditionalOnProperty(name = "application.cache.type", havingValue = "redis")
public class RedisCacheConfig {

    /**
     * 构建支持多缓存空间独立 TTL 与 JSON 序列化的 {@link RedisCacheManager}。
     *
     * @param connectionFactory    Redis 连接工厂
     * @param sessionTimeoutMillis 会话超时时间（毫秒）
     * @param lockMinutes          登录失败锁定分钟数
     * @param keyPrefix            缓存键前缀
     * @return CacheManager 实例
     */
    @Bean
    public CacheManager redisCacheManager(
            RedisConnectionFactory connectionFactory,
            @Value("${application.authentication.session.timeoutmillis:1800000}") long sessionTimeoutMillis,
            @Value("${application.authentication.login-fail.lock-minutes:15}") long lockMinutes,
            @Value("${application.cache.redis-key-prefix:wety:cache:}") String keyPrefix) {
        RedisCacheConfiguration baseConfig = buildBaseConfig(keyPrefix, Duration.ofMinutes(30));

        Map<String, RedisCacheConfiguration> cacheConfigs = HashMap.newHashMap(8);
        cacheConfigs.put(CacheConfiguration.CACHE_CAPTCHA, buildBaseConfig(keyPrefix, Duration.ofMinutes(5)));
        cacheConfigs.put(CacheConfiguration.CACHE_AUTH_SESSION,
                buildBaseConfig(keyPrefix, Duration.ofMillis(Math.max(sessionTimeoutMillis, 60_000L))));
        cacheConfigs.put(CacheConfiguration.CACHE_LOGIN_FAIL_COUNT,
                buildBaseConfig(keyPrefix, Duration.ofMinutes(Math.max(lockMinutes, 1L))));
        cacheConfigs.put(CacheConfiguration.CACHE_DEPT_TREE, buildBaseConfig(keyPrefix, Duration.ofMinutes(10)));
        cacheConfigs.put(CacheConfiguration.CACHE_SYS_DICT, buildBaseConfig(keyPrefix, Duration.ofMinutes(30)));
        cacheConfigs.put(CacheConfiguration.CACHE_SYS_CONFIG, buildBaseConfig(keyPrefix, Duration.ofMinutes(30)));

        return RedisCacheManager.builder(connectionFactory)
                .cacheDefaults(baseConfig)
                .withInitialCacheConfigurations(cacheConfigs)
                .transactionAware()
                .build();
    }

    private RedisCacheConfiguration buildBaseConfig(String keyPrefix, Duration ttl) {
        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        mapper.activateDefaultTyping(
                LaissezFaireSubTypeValidator.instance,
                ObjectMapper.DefaultTyping.NON_FINAL,
                JsonTypeInfo.As.PROPERTY
        );
        GenericJackson2JsonRedisSerializer valueSerializer = new GenericJackson2JsonRedisSerializer(mapper);
        return RedisCacheConfiguration.defaultCacheConfig()
                .entryTtl(ttl)
                .prefixCacheNameWith(keyPrefix)
                .serializeKeysWith(RedisSerializationContext.SerializationPair.fromSerializer(new StringRedisSerializer()))
                .serializeValuesWith(RedisSerializationContext.SerializationPair.fromSerializer(valueSerializer))
                .disableCachingNullValues();
    }
}
