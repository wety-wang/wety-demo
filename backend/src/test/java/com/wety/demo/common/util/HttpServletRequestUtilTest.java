package com.wety.demo.common.util;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * {@link HttpServletRequestUtil} 可信代理 IP 提取与防伪造单元测试。
 */
class HttpServletRequestUtilTest {

    @Test
    void getClientIpAddr_shouldIgnoreSpoofedHeadersFromUntrustedRemoteAddr() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("203.0.113.9");
        request.addHeader("X-Forwarded-For", "1.1.1.1");
        request.addHeader("X-Real-IP", "8.8.8.8");

        assertEquals("203.0.113.9", HttpServletRequestUtil.getClientIpAddr(request));
    }

    @Test
    void getClientIpAddr_shouldParseRightmostUntrustedIpWhenBehindTrustedProxy() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("172.18.0.5");
        // 即使攻击者伪造最左侧 9.9.9.9，从右往左跳过可信代理 10.0.0.2 后应准确提取真实入口 IP 198.51.100.77
        request.addHeader("X-Forwarded-For", "9.9.9.9, 198.51.100.77, 10.0.0.2");

        assertEquals("198.51.100.77", HttpServletRequestUtil.getClientIpAddr(request));
    }

    @Test
    void getClientIpAddr_shouldRespectCustomTrustedProxiesAndLoopback() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("127.0.0.1");
        request.addHeader("X-Real-IP", "198.51.100.12");

        assertEquals("198.51.100.12", HttpServletRequestUtil.getClientIpAddr(request));
        assertEquals("127.0.0.1", HttpServletRequestUtil.getClientIpAddr(request, List.of("10.0.0.0/8")));
    }
}
