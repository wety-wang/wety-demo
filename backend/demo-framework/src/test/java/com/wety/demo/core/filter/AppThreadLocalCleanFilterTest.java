package com.wety.demo.core.filter;

import com.wety.demo.common.entity.AccountEntity;
import com.wety.demo.core.misc.AppThreadLocal;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * {@link AppThreadLocalCleanFilter} 与 {@link AppThreadLocal} 单元测试。
 */
class AppThreadLocalCleanFilterTest {

    @AfterEach
    void tearDown() {
        AppThreadLocal.getInstance().removeBinding();
        MDC.clear();
    }

    @Test
    void doFilter_shouldPropagateTraceIdAndCleanThreadContextOnException() throws ServletException, IOException {
        AppThreadLocalCleanFilter filter = new AppThreadLocalCleanFilter();
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/bac/test");
        request.addHeader(AppThreadLocalCleanFilter.REQUEST_ID_HEADER, "trace-req-001");
        MockHttpServletResponse response = new MockHttpServletResponse();

        FilterChain throwingChain = (req, res) -> {
            assertEquals("trace-req-001", MDC.get(AppThreadLocalCleanFilter.MDC_TRACE_ID_KEY));
            assertEquals("trace-req-001", AppThreadLocal.getInstance().getTraceId());
            throw new RuntimeException("boom");
        };

        assertThrows(RuntimeException.class, () -> filter.doFilter(request, response, throwingChain));
        assertEquals("trace-req-001", response.getHeader(AppThreadLocalCleanFilter.REQUEST_ID_HEADER));
        assertNull(MDC.get(AppThreadLocalCleanFilter.MDC_TRACE_ID_KEY));
        assertNull(AppThreadLocal.getInstance().get());
    }

    @Test
    void doFilter_shouldGenerateTraceIdWhenIncomingHeaderMissing() throws ServletException, IOException {
        AppThreadLocalCleanFilter filter = new AppThreadLocalCleanFilter();
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/bac/test");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, (req, res) -> assertNotNull(MDC.get(AppThreadLocalCleanFilter.MDC_TRACE_ID_KEY)));

        assertNotNull(response.getHeader(AppThreadLocalCleanFilter.REQUEST_ID_HEADER));
        assertNull(MDC.get(AppThreadLocalCleanFilter.MDC_TRACE_ID_KEY));
        assertNull(AppThreadLocal.getInstance().get());
    }

    @Test
    void putCurrentAccount_shouldOverwriteExistingAccount() {
        AccountEntity first = new AccountEntity();
        first.setCode("acc-1");
        AccountEntity second = new AccountEntity();
        second.setCode("acc-2");

        AppThreadLocal.getInstance().putCurrentAccount(first);
        assertEquals("acc-1", AppThreadLocal.getInstance().getCurrentAccount().getCode());

        AppThreadLocal.getInstance().putCurrentAccount(second);
        assertEquals("acc-2", AppThreadLocal.getInstance().getCurrentAccount().getCode());
    }
}
