package com.wety.demo.common.util;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@link IpLocationUtils} 与 {@link HttpServletRequestUtil#matchesAnyRule} 单元测试。
 */
class IpLocationUtilsTest {

    @Test
    void resolve_shouldHandleIntranetPublicAndInvalidIps() {
        assertEquals("未知", IpLocationUtils.resolve(null));
        assertEquals("未知", IpLocationUtils.resolve("   "));
        assertEquals("未知", IpLocationUtils.resolve("not-an-ip"));
        assertEquals("内网IP", IpLocationUtils.resolve("127.0.0.1"));
        assertEquals("内网IP", IpLocationUtils.resolve("::1"));
        assertEquals("内网IP", IpLocationUtils.resolve("192.168.1.88"));
        assertEquals("内网IP", IpLocationUtils.resolve("10.12.34.56"));

        String publicLocation = IpLocationUtils.resolve("114.114.114.114");
        assertNotEquals("未知", publicLocation);
        assertNotEquals("内网IP", publicLocation);
        assertTrue(publicLocation.contains("中国"), "期望包含中国，实际为: " + publicLocation);
    }

    @Test
    void matchesAnyRule_shouldSupportExactIpAndCidr() {
        List<String> rules = HttpServletRequestUtil.parseIpRules("192.168.10.0/24, 203.0.113.5");
        assertTrue(HttpServletRequestUtil.matchesAnyRule("192.168.10.42", rules));
        assertTrue(HttpServletRequestUtil.matchesAnyRule("203.0.113.5", rules));
        assertFalse(HttpServletRequestUtil.matchesAnyRule("192.168.11.42", rules));
    }
}
