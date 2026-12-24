package com.wety.demo.core.aop;

import com.wety.demo.common.constant.GlobalConst;
import com.wety.demo.common.constant.OperationType;
import com.wety.demo.common.exception.CustomException;
import com.wety.demo.core.annotation.OperationLog;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.reflect.MethodSignature;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@link UserOperationLogAop} QueryString 脱敏与失败原因采集单元测试。
 */
class UserOperationLogAopTest {

    @Test
    void sanitizeQueryString_shouldMaskSensitiveParameters() {
        String raw = "page=1&password=123456&token=abc.def&sign=xyz&userSecret=s1&name=alice";
        String sanitized = UserOperationLogAop.sanitizeQueryString(raw);
        assertEquals("page=1&password=***&token=***&sign=***&userSecret=***&name=alice", sanitized);
        assertEquals("", UserOperationLogAop.sanitizeQueryString(null));
    }

    @Test
    void extractFailReason_shouldHandleBusinessAndSystemExceptions() {
        assertEquals("选品单中的产品均已下架，无法生成PPT",
                UserOperationLogAop.extractFailReason(new CustomException("选品单中的产品均已下架，无法生成PPT", 400)));
        assertEquals("业务处理失败",
                UserOperationLogAop.extractFailReason(new CustomException("   ", 400)));
        assertEquals("连接超时",
                UserOperationLogAop.extractFailReason(new IllegalStateException(" 连接超时 ")));
        assertEquals("参数非法",
                UserOperationLogAop.extractFailReason(new RuntimeException(new IllegalArgumentException("参数非法"))));
        assertEquals("NullPointerException",
                UserOperationLogAop.extractFailReason(new NullPointerException()));
        assertNull(UserOperationLogAop.extractFailReason(null));
    }

    @Test
    void userOperationLogAround_shouldRecordFailReasonAndRethrowException() throws Throwable {
        UserOperationLogAop aop = new UserOperationLogAop();
        OperationLogWriter writer = mock(OperationLogWriter.class);
        ReflectionTestUtils.setField(aop, "operationLogWriter", writer);

        Method method = SampleOperationController.class.getMethod("generate");
        OperationLog annotation = method.getAnnotation(OperationLog.class);

        ProceedingJoinPoint joinPoint = mock(ProceedingJoinPoint.class);
        MethodSignature signature = mock(MethodSignature.class);
        when(signature.getMethod()).thenReturn(method);
        when(signature.getDeclaringType()).thenReturn(SampleOperationController.class);
        when(joinPoint.getSignature()).thenReturn(signature);
        when(joinPoint.getArgs()).thenReturn(new Object[0]);

        CustomException expected = new CustomException("选品单中的产品均已下架，无法生成PPT", 400);
        when(joinPoint.proceed()).thenThrow(expected);

        CustomException actual = assertThrows(CustomException.class, () -> aop.userOperationLogAround(joinPoint, annotation));
        assertSame(expected, actual);

        ArgumentCaptor<OperationLogRecord> captor = ArgumentCaptor.forClass(OperationLogRecord.class);
        verify(writer).writeAsync(captor.capture());
        OperationLogRecord record = captor.getValue();
        assertEquals(GlobalConst.FAIL, record.getResult());
        assertEquals("选品单中的产品均已下架，无法生成PPT", record.getFailReason());
        assertEquals("生成PPT", record.getDescription());
    }

    @Test
    void userOperationLogAround_shouldLeaveFailReasonNullOnSuccess() throws Throwable {
        UserOperationLogAop aop = new UserOperationLogAop();
        OperationLogWriter writer = mock(OperationLogWriter.class);
        ReflectionTestUtils.setField(aop, "operationLogWriter", writer);

        Method method = SampleOperationController.class.getMethod("generate");
        OperationLog annotation = method.getAnnotation(OperationLog.class);

        ProceedingJoinPoint joinPoint = mock(ProceedingJoinPoint.class);
        MethodSignature signature = mock(MethodSignature.class);
        when(signature.getMethod()).thenReturn(method);
        when(signature.getDeclaringType()).thenReturn(SampleOperationController.class);
        when(joinPoint.getSignature()).thenReturn(signature);
        when(joinPoint.getArgs()).thenReturn(new Object[0]);
        when(joinPoint.proceed()).thenReturn("ok");

        Object ret = aop.userOperationLogAround(joinPoint, annotation);
        assertEquals("ok", ret);

        ArgumentCaptor<OperationLogRecord> captor = ArgumentCaptor.forClass(OperationLogRecord.class);
        verify(writer).writeAsync(captor.capture());
        OperationLogRecord record = captor.getValue();
        assertEquals(GlobalConst.SUCCESS, record.getResult());
        assertNull(record.getFailReason());
    }

    static class SampleOperationController {

        @OperationLog(operationType = OperationType.CREATE, descriptionTemplate = "'生成PPT'")
        public String generate() {
            return "ok";
        }
    }
}
