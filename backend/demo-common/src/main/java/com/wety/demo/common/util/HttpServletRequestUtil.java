package com.wety.demo.common.util;

import jakarta.servlet.http.HttpServletRequest;
import org.apache.commons.lang3.StringUtils;

import java.net.InetAddress;
import java.util.Arrays;
import java.util.List;

/**
 * HTTP 请求客户端 IP 安全解析工具。
 *
 * <p>仅当直接来源地址（{@code request.getRemoteAddr()}）属于可信反向代理网段时，
 * 才解析 {@code X-Forwarded-For} / {@code X-Real-IP} 头部，并从右往左剥离可信代理节点，
 * 防止攻击者伪造请求头绕过 IP 限流或污染审计日志。</p>
 *
 * @author wety
 */
public class HttpServletRequestUtil {

    /** 默认可信代理网段（本地回环与常见私有反向代理网段）。 */
    public static final List<String> DEFAULT_TRUSTED_PROXIES = List.of(
            "127.0.0.1",
            "::1",
            "0:0:0:0:0:0:0:1",
            "10.0.0.0/8",
            "172.16.0.0/12",
            "192.168.0.0/16"
    );

    private HttpServletRequestUtil() {
    }

    /**
     * 使用默认可信代理网段安全提取客户端 IP。
     *
     * @param request HTTP 请求
     * @return 客户端 IP
     */
    public static String getClientIpAddr(HttpServletRequest request) {
        return getClientIpAddr(request, DEFAULT_TRUSTED_PROXIES);
    }

    /**
     * 根据指定的可信代理列表安全提取客户端真实 IP。
     *
     * @param request        HTTP 请求
     * @param trustedProxies 可信代理 IP 或 CIDR 列表
     * @return 客户端真实 IP
     */
    public static String getClientIpAddr(HttpServletRequest request, List<String> trustedProxies) {
        if (request == null) {
            return null;
        }
        String remoteAddr = normalizeIp(request.getRemoteAddr());
        if (!isTrustedProxy(remoteAddr, trustedProxies)) {
            return remoteAddr;
        }

        String xff = request.getHeader("X-Forwarded-For");
        if (StringUtils.isNotBlank(xff)) {
            String[] segments = xff.split(",");
            // 从右往左跳过可信反向代理节点，取第一个不可信的真实客户端地址，防止左侧头伪造
            for (int i = segments.length - 1; i >= 0; i--) {
                String candidate = normalizeIp(segments[i]);
                if (StringUtils.isBlank(candidate) || "unknown".equalsIgnoreCase(candidate)) {
                    continue;
                }
                if (!isTrustedProxy(candidate, trustedProxies)) {
                    return candidate;
                }
            }
            for (int i = 0; i < segments.length; i++) {
                String candidate = normalizeIp(segments[i]);
                if (StringUtils.isNotBlank(candidate) && !"unknown".equalsIgnoreCase(candidate)) {
                    return candidate;
                }
            }
        }

        String realIp = normalizeIp(request.getHeader("X-Real-IP"));
        if (StringUtils.isNotBlank(realIp) && !"unknown".equalsIgnoreCase(realIp)) {
            return realIp;
        }
        return remoteAddr;
    }

    /**
     * 判断指定 IP 是否命中规则列表（支持单 IP、通配 {@code *}、IPv4/IPv6 CIDR 网段及回环等效）。
     *
     * @param ip    目标 IP
     * @param rules 规则列表
     * @return 是否命中
     */
    public static boolean matchesAnyRule(String ip, List<String> rules) {
        if (StringUtils.isBlank(ip) || rules == null || rules.isEmpty()) {
            return false;
        }
        String normalizedIp = normalizeIp(ip);
        for (String rule : rules) {
            if (StringUtils.isBlank(rule)) {
                continue;
            }
            String trimmedRule = rule.trim();
            if ("*".equals(trimmedRule)) {
                return true;
            }
            if (trimmedRule.contains("/")) {
                if (matchesCidr(normalizedIp, trimmedRule)) {
                    return true;
                }
            } else if (trimmedRule.equalsIgnoreCase(normalizedIp)
                    || (isLoopback(trimmedRule) && isLoopback(normalizedIp))) {
                return true;
            }
        }
        return false;
    }

    /**
     * 解析逗号分隔的 IP/CIDR 规则字符串为规范化列表。
     *
     * @param raw 逗号分隔配置字符串
     * @return 规则列表
     */
    public static List<String> parseIpRules(String raw) {
        if (StringUtils.isBlank(raw)) {
            return List.of();
        }
        return Arrays.stream(raw.split(","))
                .map(String::trim)
                .filter(StringUtils::isNotBlank)
                .toList();
    }

    static boolean isTrustedProxy(String ip, List<String> trustedProxies) {
        return matchesAnyRule(ip, trustedProxies);
    }

    private static boolean matchesCidr(String ip, String cidr) {
        String[] parts = cidr.split("/");
        if (parts.length != 2) {
            return false;
        }
        try {
            int prefixLength = Integer.parseInt(parts[1].trim());
            byte[] addrBytes = InetAddress.getByName(ip).getAddress();
            byte[] networkBytes = InetAddress.getByName(parts[0].trim()).getAddress();
            if (addrBytes.length != networkBytes.length) {
                return false;
            }
            int maxBits = addrBytes.length * 8;
            if (prefixLength < 0 || prefixLength > maxBits) {
                return false;
            }
            int fullBytes = prefixLength / 8;
            int remainingBits = prefixLength % 8;
            for (int i = 0; i < fullBytes; i++) {
                if (addrBytes[i] != networkBytes[i]) {
                    return false;
                }
            }
            if (remainingBits > 0) {
                int mask = (0xFF << (8 - remainingBits)) & 0xFF;
                return (addrBytes[fullBytes] & mask) == (networkBytes[fullBytes] & mask);
            }
            return true;
        } catch (Exception ex) {
            return false;
        }
    }

    private static boolean isLoopback(String ip) {
        return "127.0.0.1".equals(ip)
                || "::1".equals(ip)
                || "0:0:0:0:0:0:0:1".equalsIgnoreCase(ip);
    }

    private static String normalizeIp(String raw) {
        if (raw == null) {
            return null;
        }
        String trimmed = raw.trim();
        if (trimmed.startsWith("[") && trimmed.endsWith("]") && trimmed.length() > 2) {
            trimmed = trimmed.substring(1, trimmed.length() - 1);
        }
        return trimmed;
    }
}
