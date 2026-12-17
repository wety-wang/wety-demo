package com.wety.demo.core.coordination;

import java.time.Duration;

/**
 * 限流与防重提交协调存储抽象。
 *
 * <p>支持单机 Caffeine 与分布式 Redis 两种实现，通过 {@code application.cache.type} 配置切换。</p>
 *
 * @author wety
 */
public interface CoordinationStore {

    /**
     * 尝试获取防重锁（仅当 Key 不存在或已过期时成功）。
     *
     * @param key 唯一锁键
     * @param ttl 锁有效期
     * @return true 表示获取成功，false 表示处于防重窗口内
     */
    boolean tryAcquireLock(String key, Duration ttl);

    /**
     * 对指定限流窗口计数器原子自增并返回当前计数。
     *
     * @param key    限流键
     * @param window 时间窗口长度
     * @return 当前窗口累计请求次数
     */
    long incrementAndGet(String key, Duration window);
}
