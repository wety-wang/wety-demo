package com.wety.demo.core.aop;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * {@link UserOperationLogAop} QueryString 脱敏单元测试。
 */
class UserOperationLogAopTest {

    @Test
    void sanitizeQueryString_shouldMaskSensitiveParameters() {
        String raw = "page=1&password=123456&token=abc.def&sign=xyz&userSecret=s1&name=alice";
        String sanitized = UserOperationLogAop.sanitizeQueryString(raw);
        assertEquals("page=1&password=***&token=***&sign=***&userSecret=***&name=alice", sanitized);
        assertEquals("", UserOperationLogAop.sanitizeQueryString(null));
    }
}
