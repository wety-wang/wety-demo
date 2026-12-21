package com.wety.demo.core.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 接口限流注解。
 *
 * @author wety
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface RateLimit {

    /**
     * 时间窗口长度（秒），默认 60 秒。
     *
     * @return 秒数
     */
    int windowSeconds() default 60;

    /**
     * 窗口期内允许的最大请求次数，默认 60 次。
     *
     * @return 最大次数
     */
    int count() default 60;

    /**
     * 限流维度，默认按客户端 IP 限流。
     *
     * @return 限流类型
     */
    LimitType limitType() default LimitType.IP;

    /**
     * 超出限流阈值时的提示消息。
     *
     * @return 错误提示
     */
    String message() default "请求过于频繁，请稍后再试";

    /**
     * 限流维度枚举。
     */
    enum LimitType {
        /** 按客户端 IP 限流。 */
        IP,
        /** 按当前登录账号限流（未登录回退为 IP）。 */
        USER,
        /** 全局接口维度限流。 */
        GLOBAL
    }
}
