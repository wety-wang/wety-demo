package com.wety.demo.module.job.task;

/**
 * 定时任务处理器白名单标记接口。
 *
 * <p>只有实现本接口且方法标注 {@link ScheduledJobMethod} 的 Spring Bean 才允许被定时任务调度器执行，
 * 防止任意 Bean 反射调用安全风险。</p>
 *
 * @author wety
 */
public interface ScheduledJobHandler {
}
