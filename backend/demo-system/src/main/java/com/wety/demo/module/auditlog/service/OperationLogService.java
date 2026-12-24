package com.wety.demo.module.auditlog.service;

import com.wety.demo.common.constant.GlobalConst;
import com.wety.demo.common.entity.DeptEntity;
import com.wety.demo.common.entity.DeptEntityRepository;
import com.wety.demo.common.entity.LoginAuditLogEntity;
import com.wety.demo.common.entity.LoginAuditLogEntityRepository;
import com.wety.demo.common.entity.OperationAuditLogEntity;
import com.wety.demo.common.entity.OperationAuditLogEntityRepository;
import com.wety.demo.common.exception.CustomException;
import com.wety.demo.common.response.PageResult;
import com.wety.demo.common.util.UUIDGenerator;
import com.wety.demo.core.aop.OperationLogRecord;
import com.wety.demo.core.aop.OperationLogWriter;
import com.wety.demo.core.datascope.DataScope;
import com.wety.demo.module.auditlog.dto.OperationLogAddDTO;
import com.wety.demo.module.auditlog.dto.OperationLogPageQueryDTO;
import com.wety.demo.module.auditlog.vo.OperationLogExportExcelVO;
import com.wety.demo.module.auditlog.vo.OperationLogInfoVO;
import jakarta.annotation.Resource;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 操作审计日志服务。
 *
 * @author wety
 */
@Service
public class OperationLogService implements OperationLogWriter {

    private static final Logger log = LoggerFactory.getLogger(OperationLogService.class);

    /** 分页查询允许排序字段白名单。 */
    private static final Set<String> ALLOWED_SORT_COLUMNS = Set.of(
            "id", "code", "modelCode", "modelName", "operationType", "result",
            "accountCode", "accountLoginName", "accountName", "clientIp", "operationTime", "durationMs"
    );

    private static final int MAX_PATH_LENGTH = 500;
    private static final int MAX_QUERY_STRING_LENGTH = 2000;
    private static final int MAX_USER_AGENT_LENGTH = 2000;
    private static final int MAX_REFERER_LENGTH = 1000;
    private static final int MAX_FAIL_REASON_LENGTH = 1000;

    @Resource
    private OperationAuditLogEntityRepository operationAuditLogEntityRepository;

    @Resource
    private LoginAuditLogEntityRepository loginAuditLogEntityRepository;

    @Resource
    private DeptEntityRepository deptEntityRepository;

    /**
     * 操作日志分页查询（受角色数据权限约束）。
     *
     * @param queryDTO 分页查询条件
     * @return 操作日志分页数据
     */
    @DataScope(deptField = "deptCode", userField = "accountCode")
    public PageResult<OperationLogInfoVO> listOperationLogPageable(OperationLogPageQueryDTO queryDTO) {
        List<Date> operationTimes = queryDTO.getOperationTime();
        if (!CollectionUtils.isEmpty(operationTimes)) {
            if (operationTimes.size() != 2 || operationTimes.get(0) == null || operationTimes.get(1) == null) {
                throw new CustomException("操作时间范围必须包含起止两个有效日期", 400);
            }
            Date beginDate = operationTimes.get(0);
            Date endDate = new Date(operationTimes.get(1).getTime() + 24 * 60 * 60 * 1000L - 1L);
            queryDTO.setOperationTime(new ArrayList<>(Arrays.asList(beginDate, endDate)));
        }
        Pageable pageable = queryDTO.getPageableWithDefault(
                ALLOWED_SORT_COLUMNS,
                new Sort.Order(Sort.Direction.DESC, "operationTime")
        );
        Page<OperationAuditLogEntity> entityPage = operationAuditLogEntityRepository.findAll(queryDTO, pageable);
        Map<String, String> deptNameMap = loadDeptNameMap(entityPage.getContent());
        return PageResult.of(entityPage, entity -> {
            OperationLogInfoVO vo = new OperationLogInfoVO(entity);
            if (StringUtils.isNotBlank(entity.getDeptCode())) {
                vo.setDeptName(deptNameMap.get(entity.getDeptCode()));
            }
            return vo;
        });
    }

    /**
     * 导出操作审计日志（受角色数据权限约束，单次最多导出 5000 条）。
     *
     * @param queryDTO 查询条件
     * @return 导出行集合
     */
    @DataScope(deptField = "deptCode", userField = "accountCode")
    public List<OperationLogExportExcelVO> listExportLogs(OperationLogPageQueryDTO queryDTO) {
        OperationLogPageQueryDTO safeQuery = queryDTO != null ? queryDTO : new OperationLogPageQueryDTO();
        List<OperationLogExportExcelVO> rows = new ArrayList<>();
        int pageNum = 1;
        while (pageNum <= 25) {
            safeQuery.setPageNumber(pageNum);
            safeQuery.setPageSize(200);
            PageResult<OperationLogInfoVO> page = listOperationLogPageable(safeQuery);
            for (OperationLogInfoVO vo : page.getContent()) {
                rows.add(OperationLogExportExcelVO.from(vo));
            }
            if (!page.hasNext()) {
                break;
            }
            pageNum++;
        }
        return rows;
    }

    /**
     * 异步写入操作审计日志，避免日志持久化阻塞业务请求线程。
     *
     * @param operationLogAddDTO 操作日志入参
     */
    @Async("auditLogExecutor")
    @Transactional(rollbackFor = Exception.class, propagation = Propagation.REQUIRES_NEW)
    public void addOperationLogAsync(OperationLogAddDTO operationLogAddDTO) {
        if (operationLogAddDTO == null) {
            return;
        }
        try {
            persistOperationLog(operationLogAddDTO);
        } catch (Exception ex) {
            log.error("异步写入操作审计日志失败，path={}", operationLogAddDTO.getPath(), ex);
        }
    }

    /**
     * 框架层 {@link OperationLogWriter} SPI 实现：将框架采集记录转换为审计 DTO 并异步入库。
     *
     * @param record 框架采集的操作日志记录
     */
    @Override
    @Async("auditLogExecutor")
    @Transactional(rollbackFor = Exception.class, propagation = Propagation.REQUIRES_NEW)
    public void writeAsync(OperationLogRecord record) {
        if (record == null) {
            return;
        }
        OperationLogAddDTO dto = toOperationLogAddDTO(record);
        try {
            persistOperationLog(dto);
        } catch (Exception ex) {
            log.error("异步写入操作审计日志失败，path={}", dto.getPath(), ex);
        }
    }

    private OperationLogAddDTO toOperationLogAddDTO(OperationLogRecord record) {
        OperationLogAddDTO dto = new OperationLogAddDTO();
        dto.setModelCode(record.getModelCode());
        dto.setModelName(record.getModelName());
        dto.setPath(record.getPath());
        dto.setHttpMethod(record.getHttpMethod());
        dto.setQueryString(record.getQueryString());
        dto.setUserAgent(record.getUserAgent());
        dto.setReferer(record.getReferer());
        dto.setRequestId(record.getRequestId());
        dto.setAccountCode(record.getAccountCode());
        dto.setAccountLoginName(record.getAccountLoginName());
        dto.setAccountName(record.getAccountName());
        dto.setDeptCode(record.getDeptCode());
        dto.setClientIp(record.getClientIp());
        dto.setOperationTime(record.getOperationTime());
        dto.setOperationType(record.getOperationType());
        dto.setResult(record.getResult());
        dto.setFailReason(record.getFailReason());
        dto.setDescription(record.getDescription());
        dto.setDurationMs(record.getDurationMs());
        dto.setLoginLogCode(record.getLoginLogCode());
        return dto;
    }

    /**
     * 添加操作日志（使用独立事务，避免业务回滚影响审计记录）。
     *
     * @param operationLogAddDTO 操作日志入参
     */
    @Transactional(rollbackFor = Exception.class, propagation = Propagation.REQUIRES_NEW)
    public void addOperationLog(OperationLogAddDTO operationLogAddDTO) {
        if (operationLogAddDTO == null) {
            return;
        }
        persistOperationLog(operationLogAddDTO);
    }

    private void persistOperationLog(OperationLogAddDTO operationLogAddDTO) {
        OperationAuditLogEntity entity = new OperationAuditLogEntity();
        entity.setCode(UUIDGenerator.generatorUUID());
        entity.setModelCode(operationLogAddDTO.getModelCode());
        entity.setModelName(operationLogAddDTO.getModelName());
        entity.setPath(StringUtils.left(operationLogAddDTO.getPath(), MAX_PATH_LENGTH));
        entity.setHttpMethod(operationLogAddDTO.getHttpMethod());
        entity.setQueryString(StringUtils.left(operationLogAddDTO.getQueryString(), MAX_QUERY_STRING_LENGTH));
        entity.setUserAgent(StringUtils.left(operationLogAddDTO.getUserAgent(), MAX_USER_AGENT_LENGTH));
        entity.setReferer(StringUtils.left(operationLogAddDTO.getReferer(), MAX_REFERER_LENGTH));
        entity.setRequestId(operationLogAddDTO.getRequestId());
        entity.setAccountCode(operationLogAddDTO.getAccountCode());
        entity.setAccountLoginName(operationLogAddDTO.getAccountLoginName());
        entity.setAccountName(operationLogAddDTO.getAccountName());
        entity.setDeptCode(operationLogAddDTO.getDeptCode());
        entity.setClientIp(operationLogAddDTO.getClientIp());
        entity.setOperationTime(operationLogAddDTO.getOperationTime());
        entity.setResult(operationLogAddDTO.getResult());
        entity.setFailReason(StringUtils.left(operationLogAddDTO.getFailReason(), MAX_FAIL_REASON_LENGTH));
        entity.setOperationType(operationLogAddDTO.getOperationType());
        entity.setDescription(operationLogAddDTO.getDescription());
        entity.setDurationMs(operationLogAddDTO.getDurationMs());

        // 关联登录日志：优先使用传入的 loginLogCode；否则根据账户最近一次登录记录填充
        try {
            String accountCode = operationLogAddDTO.getAccountCode();
            String loginLogCodeFromDto = operationLogAddDTO.getLoginLogCode();
            if (loginLogCodeFromDto != null && !loginLogCodeFromDto.isEmpty()) {
                Optional<LoginAuditLogEntity> byCodeOpt = loginAuditLogEntityRepository.findByCode(loginLogCodeFromDto);
                byCodeOpt.ifPresent(login -> entity.setLoginLogCode(login.getCode()));
            } else if (accountCode != null && !"-".equals(accountCode)) {
                Optional<LoginAuditLogEntity> latestLoginOpt = loginAuditLogEntityRepository.findFirstByAccountCodeOrderByOperationTimeDesc(accountCode);
                latestLoginOpt.ifPresent(login -> entity.setLoginLogCode(login.getCode()));
            }
        } catch (Exception e) {
            log.warn("关联登录日志编码/ID失败，忽略该次关联", e);
            entity.setLoginLogCode("");
        }

        operationAuditLogEntityRepository.save(entity);
    }

    /**
     * 批量加载日志列表涉及的部门编码与名称映射，避免逐行查询导致 N+1。
     *
     * @param logs 操作日志列表
     * @return 部门编码到名称的映射
     */
    private Map<String, String> loadDeptNameMap(List<OperationAuditLogEntity> logs) {
        if (CollectionUtils.isEmpty(logs)) {
            return Collections.emptyMap();
        }
        Set<String> deptCodes = logs.stream()
                .map(OperationAuditLogEntity::getDeptCode)
                .filter(StringUtils::isNotBlank)
                .collect(Collectors.toSet());
        if (deptCodes.isEmpty()) {
            return Collections.emptyMap();
        }
        List<DeptEntity> depts = deptEntityRepository.findAllByCodeInAndDeleted(deptCodes, GlobalConst.NOT);
        return depts.stream().collect(Collectors.toMap(DeptEntity::getCode, DeptEntity::getName, (a, b) -> a));
    }
}
