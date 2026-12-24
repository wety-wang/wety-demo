package com.wety.demo.module.auditlog.service;

import com.wety.demo.common.constant.GlobalConst;
import com.wety.demo.common.entity.LoginAuditLogEntityRepository;
import com.wety.demo.common.entity.OperationAuditLogEntity;
import com.wety.demo.common.entity.OperationAuditLogEntityRepository;
import com.wety.demo.core.aop.OperationLogRecord;
import com.wety.demo.module.auditlog.dto.OperationLogAddDTO;
import com.wety.demo.module.auditlog.vo.OperationLogExportExcelVO;
import com.wety.demo.module.auditlog.vo.OperationLogInfoVO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Date;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;

/**
 * {@link OperationLogService} 异步入库与字段截断单元测试。
 */
@ExtendWith(MockitoExtension.class)
class OperationLogServiceTest {

    @Mock
    private OperationAuditLogEntityRepository operationAuditLogEntityRepository;

    @Mock
    private LoginAuditLogEntityRepository loginAuditLogEntityRepository;

    @InjectMocks
    private OperationLogService operationLogService;

    @Test
    void addOperationLogAsync_shouldTruncateOversizedFields() {
        OperationLogAddDTO dto = new OperationLogAddDTO();
        dto.setPath("p".repeat(600));
        dto.setQueryString("q".repeat(2500));
        dto.setUserAgent("u".repeat(2500));
        dto.setReferer("r".repeat(1500));
        dto.setFailReason("f".repeat(1200));
        dto.setAccountCode("-");
        dto.setOperationTime(new Date());

        operationLogService.addOperationLogAsync(dto);

        ArgumentCaptor<OperationAuditLogEntity> captor = ArgumentCaptor.forClass(OperationAuditLogEntity.class);
        verify(operationAuditLogEntityRepository).save(captor.capture());
        OperationAuditLogEntity saved = captor.getValue();

        assertEquals(500, saved.getPath().length());
        assertEquals(2000, saved.getQueryString().length());
        assertEquals(2000, saved.getUserAgent().length());
        assertEquals(1000, saved.getReferer().length());
        assertEquals(1000, saved.getFailReason().length());
    }

    @Test
    void writeAsync_shouldConvertOperationLogRecordAndTruncateOversizedFields() {
        OperationLogRecord record = new OperationLogRecord();
        record.setPath("p".repeat(600));
        record.setQueryString("q".repeat(2500));
        record.setUserAgent("u".repeat(2500));
        record.setReferer("r".repeat(1500));
        record.setResult(GlobalConst.FAIL);
        record.setFailReason("f".repeat(1200));
        record.setAccountCode("-");
        record.setOperationTime(new Date());

        operationLogService.writeAsync(record);

        ArgumentCaptor<OperationAuditLogEntity> captor = ArgumentCaptor.forClass(OperationAuditLogEntity.class);
        verify(operationAuditLogEntityRepository).save(captor.capture());
        OperationAuditLogEntity saved = captor.getValue();

        assertEquals(500, saved.getPath().length());
        assertEquals(2000, saved.getQueryString().length());
        assertEquals(2000, saved.getUserAgent().length());
        assertEquals(1000, saved.getReferer().length());
        assertEquals(1000, saved.getFailReason().length());
        assertEquals(GlobalConst.FAIL, saved.getResult());

        OperationLogInfoVO infoVO = new OperationLogInfoVO(saved);
        assertEquals(saved.getFailReason(), infoVO.getFailReason());
        OperationLogExportExcelVO excelVO = OperationLogExportExcelVO.from(infoVO);
        assertEquals(saved.getFailReason(), excelVO.getFailReason());
    }
}
