package com.wety.demo.core.aop;

import com.wety.demo.common.entity.LoginAuditLogEntityRepository;
import com.wety.demo.common.entity.OperationAuditLogEntity;
import com.wety.demo.common.entity.OperationAuditLogEntityRepository;
import com.wety.demo.module.auditlog.dto.OperationLogAddDTO;
import com.wety.demo.module.auditlog.service.OperationLogService;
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
 * {@link UserOperationLogAop} 与 {@link OperationLogService} 脱敏截断单元测试。
 */
@ExtendWith(MockitoExtension.class)
class UserOperationLogAopTest {

    @Mock
    private OperationAuditLogEntityRepository operationAuditLogEntityRepository;

    @Mock
    private LoginAuditLogEntityRepository loginAuditLogEntityRepository;

    @InjectMocks
    private OperationLogService operationLogService;

    @Test
    void sanitizeQueryString_shouldMaskSensitiveParameters() {
        String raw = "page=1&password=123456&token=abc.def&sign=xyz&userSecret=s1&name=alice";
        String sanitized = UserOperationLogAop.sanitizeQueryString(raw);
        assertEquals("page=1&password=***&token=***&sign=***&userSecret=***&name=alice", sanitized);
        assertEquals("", UserOperationLogAop.sanitizeQueryString(null));
    }

    @Test
    void addOperationLogAsync_shouldTruncateOversizedFields() {
        OperationLogAddDTO dto = new OperationLogAddDTO();
        dto.setPath("p".repeat(600));
        dto.setQueryString("q".repeat(2500));
        dto.setUserAgent("u".repeat(2500));
        dto.setReferer("r".repeat(1500));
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
    }
}
