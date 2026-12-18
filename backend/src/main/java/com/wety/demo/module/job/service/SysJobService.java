package com.wety.demo.module.job.service;

import com.wety.demo.common.constant.GlobalConst;
import com.wety.demo.common.entity.AccountEntity;
import com.wety.demo.common.entity.SysJobEntity;
import com.wety.demo.common.entity.SysJobEntityRepository;
import com.wety.demo.common.entity.SysJobLogEntityRepository;
import com.wety.demo.common.exception.CustomException;
import com.wety.demo.common.response.PageResult;
import com.wety.demo.common.util.UUIDGenerator;
import com.wety.demo.core.misc.AppThreadLocal;
import com.wety.demo.module.job.dto.SysJobAddDTO;
import com.wety.demo.module.job.dto.SysJobLogPageQueryDTO;
import com.wety.demo.module.job.dto.SysJobPageQueryDTO;
import com.wety.demo.module.job.dto.SysJobStatusUpdateDTO;
import com.wety.demo.module.job.dto.SysJobUpdateDTO;
import com.wety.demo.module.job.vo.JobHandlerOptionVO;
import com.wety.demo.module.job.vo.SysJobLogVO;
import com.wety.demo.module.job.vo.SysJobVO;
import jakarta.annotation.Resource;
import org.apache.commons.lang3.StringUtils;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.scheduling.support.CronExpression;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;
import java.util.List;
import java.util.Set;

/**
 * 定时任务管理与调度控制服务。
 *
 * @author wety
 */
@Service
@Transactional(readOnly = true)
public class SysJobService {

    private static final Set<String> ALLOWED_JOB_SORT_COLUMNS = Set.of(
            "id", "jobName", "jobGroup", "status", "updateTime", "createTime"
    );

    private static final Set<String> ALLOWED_LOG_SORT_COLUMNS = Set.of(
            "id", "status", "durationMs", "startTime", "endTime"
    );

    @Resource
    private SysJobEntityRepository sysJobEntityRepository;

    @Resource
    private SysJobLogEntityRepository sysJobLogEntityRepository;

    @Resource
    private SysJobScheduler sysJobScheduler;

    /**
     * 分页查询定时任务。
     *
     * @param queryDTO 查询条件
     * @return 任务分页列表
     */
    public PageResult<SysJobVO> listPageable(SysJobPageQueryDTO queryDTO) {
        SysJobPageQueryDTO safeQuery = queryDTO != null ? queryDTO : new SysJobPageQueryDTO();
        safeQuery.setJobName(StringUtils.trimToNull(safeQuery.getJobName()));
        safeQuery.setJobGroup(StringUtils.trimToNull(safeQuery.getJobGroup()));
        safeQuery.setDeleted(GlobalConst.NOT);
        if (safeQuery.getPageNumber() == null) {
            safeQuery.setPageNumber(1);
        }
        if (safeQuery.getPageSize() == null) {
            safeQuery.setPageSize(10);
        }
        Pageable pageable = safeQuery.getPageableWithDefault(ALLOWED_JOB_SORT_COLUMNS, Sort.Order.desc("updateTime"));
        return PageResult.of(sysJobEntityRepository.findAll(safeQuery, pageable), SysJobVO::new);
    }

    /**
     * 新增定时任务。
     *
     * @param addDTO 新增参数
     */
    @Transactional(rollbackFor = Exception.class)
    public void add(SysJobAddDTO addDTO) {
        if (addDTO == null) {
            throw new CustomException("任务参数不能为空");
        }
        String cron = validateCron(addDTO.getCronExpression());
        String beanName = addDTO.getBeanName().trim();
        String methodName = addDTO.getMethodName().trim();
        sysJobScheduler.assertWhitelistedHandler(beanName, methodName);

        String operator = currentAccountCode();
        Date now = new Date();
        SysJobEntity entity = new SysJobEntity();
        entity.setCode(UUIDGenerator.generatorUUID());
        entity.setJobName(addDTO.getJobName().trim());
        entity.setJobGroup(StringUtils.defaultIfBlank(StringUtils.trimToNull(addDTO.getJobGroup()), "DEFAULT"));
        entity.setBeanName(beanName);
        entity.setMethodName(methodName);
        entity.setMethodParams(StringUtils.trimToNull(addDTO.getMethodParams()));
        entity.setCronExpression(cron);
        entity.setStatus(addDTO.getStatus() != null ? addDTO.getStatus() : SysJobScheduler.STATUS_PAUSED);
        entity.setConcurrent(addDTO.getConcurrent() != null ? addDTO.getConcurrent() : 0);
        entity.setRemark(StringUtils.trimToNull(addDTO.getRemark()));
        entity.setCreateUser(operator);
        entity.setUpdateUser(operator);
        entity.setCreateTime(now);
        entity.setUpdateTime(now);
        entity.setDeleted(GlobalConst.NOT);
        sysJobEntityRepository.save(entity);

        sysJobScheduler.scheduleOrRefresh(entity);
    }

    /**
     * 修改定时任务并同步刷新调度器。
     *
     * @param updateDTO 修改参数
     */
    @Transactional(rollbackFor = Exception.class)
    public void update(SysJobUpdateDTO updateDTO) {
        if (updateDTO == null || StringUtils.isBlank(updateDTO.getCode())) {
            throw new CustomException("任务编码不能为空");
        }
        SysJobEntity entity = getUndeletedJob(updateDTO.getCode().trim());
        String cron = validateCron(updateDTO.getCronExpression());
        String beanName = updateDTO.getBeanName().trim();
        String methodName = updateDTO.getMethodName().trim();
        sysJobScheduler.assertWhitelistedHandler(beanName, methodName);

        entity.setJobName(updateDTO.getJobName().trim());
        entity.setJobGroup(StringUtils.defaultIfBlank(StringUtils.trimToNull(updateDTO.getJobGroup()), "DEFAULT"));
        entity.setBeanName(beanName);
        entity.setMethodName(methodName);
        entity.setMethodParams(StringUtils.trimToNull(updateDTO.getMethodParams()));
        entity.setCronExpression(cron);
        if (updateDTO.getConcurrent() != null) {
            entity.setConcurrent(updateDTO.getConcurrent());
        }
        entity.setRemark(StringUtils.trimToNull(updateDTO.getRemark()));
        entity.setUpdateUser(currentAccountCode());
        entity.setUpdateTime(new Date());
        sysJobEntityRepository.save(entity);

        sysJobScheduler.scheduleOrRefresh(entity);
    }

    /**
     * 启停定时任务。
     *
     * @param statusUpdateDTO 启停参数
     */
    @Transactional(rollbackFor = Exception.class)
    public void updateStatus(SysJobStatusUpdateDTO statusUpdateDTO) {
        if (statusUpdateDTO == null || StringUtils.isBlank(statusUpdateDTO.getCode()) || statusUpdateDTO.getStatus() == null) {
            throw new CustomException("启停参数不完整");
        }
        SysJobEntity entity = getUndeletedJob(statusUpdateDTO.getCode().trim());
        entity.setStatus(statusUpdateDTO.getStatus());
        entity.setUpdateUser(currentAccountCode());
        entity.setUpdateTime(new Date());
        sysJobEntityRepository.save(entity);

        sysJobScheduler.scheduleOrRefresh(entity);
    }

    /**
     * 软删除定时任务并停止调度。
     *
     * @param code 任务业务编码
     */
    @Transactional(rollbackFor = Exception.class)
    public void delete(String code) {
        if (StringUtils.isBlank(code)) {
            throw new CustomException("任务编码不能为空");
        }
        SysJobEntity entity = getUndeletedJob(code.trim());
        entity.setStatus(SysJobScheduler.STATUS_PAUSED);
        entity.setDeleted(GlobalConst.YESI);
        entity.setUpdateUser(currentAccountCode());
        entity.setUpdateTime(new Date());
        sysJobEntityRepository.save(entity);

        sysJobScheduler.cancel(entity.getCode());
    }

    /**
     * 立即执行一次指定任务（异步触发）。
     *
     * @param code 任务业务编码
     */
    public void runOnce(String code) {
        if (StringUtils.isBlank(code)) {
            throw new CustomException("任务编码不能为空");
        }
        SysJobEntity entity = getUndeletedJob(code.trim());
        sysJobScheduler.runOnceAsync(entity);
    }

    /**
     * 分页查询定时任务执行日志。
     *
     * @param queryDTO 查询条件
     * @return 执行日志分页列表
     */
    public PageResult<SysJobLogVO> listLogPageable(SysJobLogPageQueryDTO queryDTO) {
        SysJobLogPageQueryDTO safeQuery = queryDTO != null ? queryDTO : new SysJobLogPageQueryDTO();
        safeQuery.setJobCode(StringUtils.trimToNull(safeQuery.getJobCode()));
        if (safeQuery.getPageNumber() == null) {
            safeQuery.setPageNumber(1);
        }
        if (safeQuery.getPageSize() == null) {
            safeQuery.setPageSize(10);
        }
        Pageable pageable = safeQuery.getPageableWithDefault(ALLOWED_LOG_SORT_COLUMNS, Sort.Order.desc("startTime"));
        return PageResult.of(sysJobLogEntityRepository.findAll(safeQuery, pageable), SysJobLogVO::new);
    }

    /**
     * 查询所有已注册的白名单任务处理器选项。
     *
     * @return 白名单处理器列表
     */
    public List<JobHandlerOptionVO> listHandlers() {
        return sysJobScheduler.listHandlers();
    }

    private String validateCron(String rawCron) {
        if (StringUtils.isBlank(rawCron)) {
            throw new CustomException("Cron表达式不能为空");
        }
        String trimmed = rawCron.trim();
        if (!CronExpression.isValidExpression(trimmed)) {
            throw new CustomException("无效的 Spring Cron 表达式：" + trimmed);
        }
        return trimmed;
    }

    private SysJobEntity getUndeletedJob(String code) {
        return sysJobEntityRepository.findByCodeAndDeleted(code, GlobalConst.NOT)
                .orElseThrow(() -> new CustomException("定时任务不存在或已删除"));
    }

    private String currentAccountCode() {
        AccountEntity current = AppThreadLocal.getInstance().getCurrentAccount();
        return current != null ? current.getCode() : null;
    }
}
