package com.wety.demo.module.job.service;

import com.wety.demo.common.constant.GlobalConst;
import com.wety.demo.common.entity.SysJobEntity;
import com.wety.demo.common.entity.SysJobEntityRepository;
import com.wety.demo.common.entity.SysJobLogEntity;
import com.wety.demo.common.entity.SysJobLogEntityRepository;
import com.wety.demo.common.exception.CustomException;
import com.wety.demo.common.util.UUIDGenerator;
import com.wety.demo.module.job.task.ScheduledJobHandler;
import com.wety.demo.module.job.task.ScheduledJobMethod;
import com.wety.demo.module.job.vo.JobHandlerOptionVO;
import jakarta.annotation.PreDestroy;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.aop.support.AopUtils;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.ApplicationContext;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;
import org.springframework.scheduling.support.CronTrigger;
import org.springframework.stereotype.Component;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 基于 Spring {@link ThreadPoolTaskScheduler} 的轻量级定时任务调度引擎。
 *
 * <p>仅调度实现 {@link ScheduledJobHandler} 且方法标注 {@link ScheduledJobMethod} 的白名单任务，
 * 每次执行自动落库 {@code sys_job_log} 耗时与异常摘要。</p>
 *
 * @author wety
 */
@Component
public class SysJobScheduler implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(SysJobScheduler.class);

    public static final int STATUS_RUNNING = 1;
    public static final int STATUS_PAUSED = 0;

    private final ApplicationContext applicationContext;
    private final SysJobEntityRepository sysJobEntityRepository;
    private final SysJobLogEntityRepository sysJobLogEntityRepository;
    private final ThreadPoolTaskScheduler taskScheduler;

    private final Map<String, ScheduledFuture<?>> scheduledFutures = new ConcurrentHashMap<>();
    private final Map<String, AtomicBoolean> runningGuards = new ConcurrentHashMap<>();
    private final Map<String, RegisteredHandler> handlerRegistry = new ConcurrentHashMap<>();

    public SysJobScheduler(
            ApplicationContext applicationContext,
            SysJobEntityRepository sysJobEntityRepository,
            SysJobLogEntityRepository sysJobLogEntityRepository) {
        this.applicationContext = applicationContext;
        this.sysJobEntityRepository = sysJobEntityRepository;
        this.sysJobLogEntityRepository = sysJobLogEntityRepository;

        this.taskScheduler = new ThreadPoolTaskScheduler();
        this.taskScheduler.setPoolSize(4);
        this.taskScheduler.setThreadNamePrefix("sys-job-");
        this.taskScheduler.setWaitForTasksToCompleteOnShutdown(true);
        this.taskScheduler.setAwaitTerminationSeconds(15);
        this.taskScheduler.initialize();
    }

    @Override
    public void run(ApplicationArguments args) {
        scanHandlers();
        try {
            List<SysJobEntity> enabledJobs = sysJobEntityRepository.findAllByStatusAndDeleted(STATUS_RUNNING, GlobalConst.NOT);
            for (SysJobEntity job : enabledJobs) {
                scheduleOrRefresh(job);
            }
            log.info("[定时任务] 启动加载完成，激活任务数: {}", scheduledFutures.size());
        } catch (Exception ex) {
            log.warn("[定时任务] 启动加载任务表失败，已跳过自动调度: {}", ex.getMessage());
        }
    }

    /**
     * 扫描白名单 {@link ScheduledJobHandler} Bean 及其方法。
     */
    public void scanHandlers() {
        handlerRegistry.clear();
        Map<String, ScheduledJobHandler> beans = applicationContext.getBeansOfType(ScheduledJobHandler.class);
        for (Map.Entry<String, ScheduledJobHandler> entry : beans.entrySet()) {
            String beanName = entry.getKey();
            ScheduledJobHandler bean = entry.getValue();
            Class<?> targetClass = AopUtils.getTargetClass(bean);
            for (Method method : targetClass.getMethods()) {
                ScheduledJobMethod annotation = method.getAnnotation(ScheduledJobMethod.class);
                if (annotation == null) {
                    continue;
                }
                Class<?>[] paramTypes = method.getParameterTypes();
                if (paramTypes.length > 1 || (paramTypes.length == 1 && !String.class.equals(paramTypes[0]))) {
                    continue;
                }
                String key = buildHandlerKey(beanName, method.getName());
                handlerRegistry.put(key, new RegisteredHandler(beanName, method.getName(),
                        StringUtils.defaultIfBlank(annotation.description(), method.getName()), bean, method));
            }
        }
    }

    /**
     * 返回所有可用白名单处理器选项。
     *
     * @return 处理器列表
     */
    public List<JobHandlerOptionVO> listHandlers() {
        if (handlerRegistry.isEmpty()) {
            scanHandlers();
        }
        List<JobHandlerOptionVO> list = new ArrayList<>();
        for (RegisteredHandler handler : handlerRegistry.values()) {
            list.add(new JobHandlerOptionVO(handler.beanName, handler.methodName, handler.description));
        }
        return list;
    }

    /**
     * 校验目标 Bean 与方法是否在白名单内。
     *
     * @param beanName   Bean 名称
     * @param methodName 方法名
     */
    public void assertWhitelistedHandler(String beanName, String methodName) {
        if (handlerRegistry.isEmpty()) {
            scanHandlers();
        }
        if (!handlerRegistry.containsKey(buildHandlerKey(beanName, methodName))) {
            throw new CustomException("任务处理器未在白名单中注册：" + beanName + "." + methodName, 400);
        }
    }

    /**
     * 调度或刷新指定定时任务；若任务状态为暂停或已删除则取消调度。
     *
     * @param job 定时任务实体
     */
    public void scheduleOrRefresh(SysJobEntity job) {
        if (job == null || StringUtils.isBlank(job.getCode())) {
            return;
        }
        cancel(job.getCode());
        if (GlobalConst.YESI.equals(job.getDeleted()) || !Integer.valueOf(STATUS_RUNNING).equals(job.getStatus())) {
            return;
        }
        String key = buildHandlerKey(job.getBeanName(), job.getMethodName());
        if (!handlerRegistry.containsKey(key)) {
            scanHandlers();
        }
        if (!handlerRegistry.containsKey(key)) {
            log.warn("[定时任务] 处理器不在白名单中，跳过调度: {}.{}", job.getBeanName(), job.getMethodName());
            return;
        }
        ScheduledFuture<?> future = taskScheduler.schedule(
                () -> executeWithLog(job),
                new CronTrigger(job.getCronExpression())
        );
        if (future != null) {
            scheduledFutures.put(job.getCode(), future);
        }
    }

    /**
     * 取消指定定时任务的后续调度。
     *
     * @param jobCode 任务业务编码
     */
    public void cancel(String jobCode) {
        if (StringUtils.isBlank(jobCode)) {
            return;
        }
        ScheduledFuture<?> existing = scheduledFutures.remove(jobCode);
        if (existing != null) {
            existing.cancel(false);
        }
    }

    /**
     * 异步立即触发一次任务执行。
     *
     * @param job 定时任务实体
     */
    public void runOnceAsync(SysJobEntity job) {
        assertWhitelistedHandler(job.getBeanName(), job.getMethodName());
        taskScheduler.execute(() -> executeWithLog(job));
    }

    /**
     * 执行白名单任务并写入 {@link SysJobLogEntity}。
     */
    void executeWithLog(SysJobEntity job) {
        boolean allowConcurrent = Integer.valueOf(1).equals(job.getConcurrent());
        AtomicBoolean guard = runningGuards.computeIfAbsent(job.getCode(), k -> new AtomicBoolean(false));
        if (!allowConcurrent && !guard.compareAndSet(false, true)) {
            log.warn("[定时任务] 上一次执行尚未结束，跳过本次并发触发: {}", job.getJobName());
            return;
        }

        Date startTime = new Date();
        long startMillis = System.currentTimeMillis();
        Integer execStatus = 1;
        String errorMsg = null;

        try {
            RegisteredHandler handler = handlerRegistry.get(buildHandlerKey(job.getBeanName(), job.getMethodName()));
            if (handler == null) {
                throw new IllegalStateException("处理器不存在: " + job.getBeanName() + "." + job.getMethodName());
            }
            if (handler.method.getParameterCount() == 0) {
                handler.method.invoke(handler.bean);
            } else {
                handler.method.invoke(handler.bean, job.getMethodParams());
            }
        } catch (Throwable ex) {
            execStatus = 0;
            Throwable root = ex.getCause() != null ? ex.getCause() : ex;
            errorMsg = StringUtils.abbreviate(root.getClass().getSimpleName() + ": " + root.getMessage(), 2000);
            log.error("[定时任务] 执行失败: {}", job.getJobName(), root);
        } finally {
            if (!allowConcurrent) {
                guard.set(false);
            }
        }

        Date endTime = new Date();
        long durationMs = Math.max(0L, System.currentTimeMillis() - startMillis);
        try {
            SysJobLogEntity logEntity = new SysJobLogEntity();
            logEntity.setCode(UUIDGenerator.generatorUUID());
            logEntity.setJobCode(job.getCode());
            logEntity.setJobName(job.getJobName());
            logEntity.setBeanName(job.getBeanName());
            logEntity.setMethodName(job.getMethodName());
            logEntity.setMethodParams(job.getMethodParams());
            logEntity.setStatus(execStatus);
            logEntity.setDurationMs(durationMs);
            logEntity.setErrorMessage(errorMsg);
            logEntity.setStartTime(startTime);
            logEntity.setEndTime(endTime);
            logEntity.setCreateTime(endTime);
            sysJobLogEntityRepository.save(logEntity);
        } catch (Exception ex) {
            log.error("[定时任务] 保存执行日志失败, jobCode={}", job.getCode(), ex);
        }
    }

    @PreDestroy
    public void shutdown() {
        scheduledFutures.values().forEach(future -> future.cancel(false));
        scheduledFutures.clear();
        taskScheduler.shutdown();
    }

    private String buildHandlerKey(String beanName, String methodName) {
        return beanName + "#" + methodName;
    }

    private record RegisteredHandler(
            String beanName,
            String methodName,
            String description,
            ScheduledJobHandler bean,
            Method method) {
    }
}
