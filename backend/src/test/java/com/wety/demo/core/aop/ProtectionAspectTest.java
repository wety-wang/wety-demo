package com.wety.demo.core.aop;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.wety.demo.common.entity.AccountEntity;
import com.wety.demo.common.exception.CustomException;
import com.wety.demo.core.annotation.RateLimit;
import com.wety.demo.core.annotation.RepeatSubmit;
import com.wety.demo.core.coordination.CaffeineCoordinationStore;
import com.wety.demo.core.misc.AppThreadLocal;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.reflect.MethodSignature;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * {@link ProtectionAspect} 与 {@link CaffeineCoordinationStore} 单元测试。
 */
class ProtectionAspectTest {

    private final CaffeineCoordinationStore store = new CaffeineCoordinationStore();
    private final ProtectionAspect aspect = new ProtectionAspect(store, new ObjectMapper());

    @AfterEach
    void tearDown() {
        AppThreadLocal.getInstance().removeBinding();
    }

    @Test
    void checkRateLimit_shouldBlockWhenExceedingLimit() throws NoSuchMethodException {
        AppThreadLocal.getInstance().setClientIp("10.0.0.8");
        JoinPoint joinPoint = mockJoinPoint("sampleMethod", new Object[]{"hello"});
        RateLimit rateLimit = SampleController.class.getMethod("sampleMethod", String.class).getAnnotation(RateLimit.class);

        aspect.checkRateLimit(joinPoint, rateLimit);
        aspect.checkRateLimit(joinPoint, rateLimit);

        CustomException ex = assertThrows(CustomException.class, () -> aspect.checkRateLimit(joinPoint, rateLimit));
        assertEquals(429, ex.getCode());
    }

    @Test
    void checkRepeatSubmit_shouldBlockDuplicateSubmissionWithinWindow() throws NoSuchMethodException {
        AccountEntity user = new AccountEntity();
        user.setCode("acc-1");
        AppThreadLocal.getInstance().putCurrentAccount(user);

        JoinPoint joinPoint = mockJoinPoint("submitOrder", new Object[]{"order-100"});
        RepeatSubmit repeatSubmit = SampleController.class.getMethod("submitOrder", String.class).getAnnotation(RepeatSubmit.class);

        aspect.checkRepeatSubmit(joinPoint, repeatSubmit);
        CustomException ex = assertThrows(CustomException.class, () -> aspect.checkRepeatSubmit(joinPoint, repeatSubmit));
        assertEquals(429, ex.getCode());

        // 不同参数不应被同一次锁拦截
        JoinPoint anotherJoinPoint = mockJoinPoint("submitOrder", new Object[]{"order-200"});
        aspect.checkRepeatSubmit(anotherJoinPoint, repeatSubmit);
    }

    private JoinPoint mockJoinPoint(String methodName, Object[] args) throws NoSuchMethodException {
        JoinPoint joinPoint = mock(JoinPoint.class);
        MethodSignature signature = mock(MethodSignature.class);
        when(signature.getDeclaringTypeName()).thenReturn(SampleController.class.getName());
        when(signature.getName()).thenReturn(methodName);
        when(signature.toShortString()).thenReturn("SampleController." + methodName);
        when(joinPoint.getSignature()).thenReturn(signature);
        when(joinPoint.getArgs()).thenReturn(args);
        return joinPoint;
    }

    static class SampleController {

        @RateLimit(count = 2, windowSeconds = 60, limitType = RateLimit.LimitType.IP)
        public void sampleMethod(String text) {
        }

        @RepeatSubmit(intervalMillis = 5000L)
        public void submitOrder(String id) {
        }
    }
}
