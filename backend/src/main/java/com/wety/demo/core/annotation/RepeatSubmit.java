package com.wety.demo.core.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 接口防重复提交注解。
 *
 * <p>在指定时间窗口内对同一用户/IP 发往同一接口且参数摘要相同的重复请求予以拦截。</p>
 *
 * @author wety
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface RepeatSubmit {

    /**
     * 防重时间窗口（毫秒），默认 5 秒。
     *
     * @return 时间窗口毫秒数
     */
    long intervalMillis() default 5000L;

    /**
     * 触发防重拦截时的提示消息。
     *
     * @return 错误提示
     */
    String message() default "请勿重复提交，请稍后再试";
}
