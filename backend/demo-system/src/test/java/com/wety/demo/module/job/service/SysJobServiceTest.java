package com.wety.demo.module.job.service;

import com.wety.demo.common.constant.GlobalConst;
import com.wety.demo.common.entity.SysJobEntity;
import com.wety.demo.common.entity.SysJobEntityRepository;
import com.wety.demo.common.entity.SysJobLogEntity;
import com.wety.demo.common.entity.SysJobLogEntityRepository;
import com.wety.demo.common.exception.CustomException;
import com.wety.demo.module.job.dto.SysJobAddDTO;
import com.wety.demo.module.job.dto.SysJobStatusUpdateDTO;
import com.wety.demo.module.job.task.SessionCleanupJobTask;
import com.wety.demo.module.system.service.OnlineSessionService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationContext;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@link SysJobService} 与 {@link SysJobScheduler} 单元测试。
 */
@ExtendWith(MockitoExtension.class)
class SysJobServiceTest {

    @Mock
    private SysJobEntityRepository sysJobEntityRepository;

    @Mock
    private SysJobLogEntityRepository sysJobLogEntityRepository;

    @Mock
    private SysJobScheduler sysJobScheduler;

    @InjectMocks
    private SysJobService sysJobService;

    @Test
    void add_shouldValidateCronAndWhitelistHandler() {
        SysJobAddDTO badCron = new SysJobAddDTO();
        badCron.setJobName("无效Cron");
        badCron.setBeanName("sessionCleanupJobTask");
        badCron.setMethodName("cleanExpiredSessions");
        badCron.setCronExpression("not-a-cron");
        assertThrows(CustomException.class, () -> sysJobService.add(badCron));

        SysJobAddDTO valid = new SysJobAddDTO();
        valid.setJobName("清理会话");
        valid.setBeanName("sessionCleanupJobTask");
        valid.setMethodName("cleanExpiredSessions");
        valid.setCronExpression("0 0 3 * * ?");
        valid.setStatus(SysJobScheduler.STATUS_RUNNING);

        sysJobService.add(valid);
        verify(sysJobScheduler).assertWhitelistedHandler("sessionCleanupJobTask", "cleanExpiredSessions");
        verify(sysJobEntityRepository).save(any(SysJobEntity.class));
        verify(sysJobScheduler).scheduleOrRefresh(any(SysJobEntity.class));
    }

    @Test
    void updateStatus_shouldRefreshScheduler() {
        SysJobEntity job = new SysJobEntity();
        job.setCode("job-1");
        job.setStatus(SysJobScheduler.STATUS_PAUSED);
        job.setDeleted(GlobalConst.NOT);
        when(sysJobEntityRepository.findByCodeAndDeleted("job-1", GlobalConst.NOT)).thenReturn(Optional.of(job));

        SysJobStatusUpdateDTO statusDto = new SysJobStatusUpdateDTO();
        statusDto.setCode("job-1");
        statusDto.setStatus(SysJobScheduler.STATUS_RUNNING);
        sysJobService.updateStatus(statusDto);

        assertEquals(SysJobScheduler.STATUS_RUNNING, job.getStatus());
        verify(sysJobScheduler).scheduleOrRefresh(job);
    }

    @Test
    void scheduler_shouldRejectUnregisteredHandlerAndRecordJobLogOnExecution() {
        ApplicationContext ctx = org.mockito.Mockito.mock(ApplicationContext.class);
        OnlineSessionService onlineService = org.mockito.Mockito.mock(OnlineSessionService.class);
        SessionCleanupJobTask taskBean = new SessionCleanupJobTask();
        ReflectionTestUtils.setField(taskBean, "onlineSessionService", onlineService);
        when(ctx.getBeansOfType(com.wety.demo.module.job.task.ScheduledJobHandler.class))
                .thenReturn(Map.of("sessionCleanupJobTask", taskBean));

        SysJobScheduler scheduler = new SysJobScheduler(ctx, sysJobEntityRepository, sysJobLogEntityRepository);
        scheduler.scanHandlers();

        assertEquals(1, scheduler.listHandlers().size());
        assertThrows(CustomException.class, () -> scheduler.assertWhitelistedHandler("evilBean", "exec"));

        SysJobEntity job = new SysJobEntity();
        job.setCode("job-clean");
        job.setJobName("清理会话");
        job.setBeanName("sessionCleanupJobTask");
        job.setMethodName("cleanExpiredSessions");
        job.setConcurrent(0);
        when(onlineService.cleanExpiredSessions()).thenReturn(3);

        scheduler.executeWithLog(job);

        ArgumentCaptor<SysJobLogEntity> logCaptor = ArgumentCaptor.forClass(SysJobLogEntity.class);
        verify(sysJobLogEntityRepository).save(logCaptor.capture());
        assertEquals(1, logCaptor.getValue().getStatus());
        assertEquals("job-clean", logCaptor.getValue().getJobCode());

        doThrow(new RuntimeException("db error")).when(onlineService).cleanExpiredSessions();
        scheduler.executeWithLog(job);
        verify(sysJobLogEntityRepository, org.mockito.Mockito.times(2)).save(logCaptor.capture());
        assertEquals(0, logCaptor.getValue().getStatus());
        assertTrue(logCaptor.getValue().getErrorMessage().contains("db error"));
        scheduler.shutdown();
    }
}
