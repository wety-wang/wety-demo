package com.wety.demo.module.job.task;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 标记 {@link ScheduledJobHandler} 中允许被动态定时任务调用的方法。
 *
 * @author wety
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface ScheduledJobMethod {

    /**
     * 任务处理器描述。
     *
     * @return 说明文字
     */
    String description() default "";
}
