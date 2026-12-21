package com.wety.demo.common.util;

import jakarta.annotation.PostConstruct;
import org.apache.commons.lang3.StringUtils;
import org.lionsoul.ip2region.xdb.Searcher;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.InputStream;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * 基于 {@code ip2region.xdb} 的离线 IP 归属地解析工具。
 *
 * <p>启动时将离线库全部加载至内存字节数组并通过 {@link Searcher#newWithBuffer(byte[])}
 * 提供完全线程安全、零网络 I/O 的微秒级查询；对内网地址直接返回“内网IP”，查询失败时安全降级为“未知”。</p>
 */
@Component
public class IpLocationUtils {

    private static final Logger log = LoggerFactory.getLogger(IpLocationUtils.class);

    private static final String XDB_CLASSPATH = "ip2region/ip2region.xdb";
    private static final String UNKNOWN_LOCATION = "未知";
    private static final String INTRANET_LOCATION = "内网IP";
    private static final java.util.regex.Pattern IPV4_PATTERN =
            java.util.regex.Pattern.compile("^(25[0-5]|2[0-4]\\d|1\\d\\d|[1-9]?\\d)(\\.(25[0-5]|2[0-4]\\d|1\\d\\d|[1-9]?\\d)){3}$");
    private static final java.util.regex.Pattern IPV6_LITERAL_PATTERN =
            java.util.regex.Pattern.compile("^[0-9a-fA-F:%.]+$");

    private static volatile Searcher searcher;
    private static volatile boolean initialized = false;

    @PostConstruct
    public void init() {
        ensureInitialized();
    }

    /**
     * 解析客户端 IP 归属地。
     *
     * @param ip 客户端 IP 字符串
     * @return 格式化后的归属地名称（如“中国 江苏省 南京市 电信”或“内网IP”/“未知”）
     */
    public static String resolve(String ip) {
        if (StringUtils.isBlank(ip) || "unknown".equalsIgnoreCase(ip.trim())) {
            return UNKNOWN_LOCATION;
        }
        String normalized = normalizeIp(ip);
        if (!isIpLiteral(normalized)) {
            return UNKNOWN_LOCATION;
        }
        try {
            InetAddress address = InetAddress.getByName(normalized);
            if (address.isLoopbackAddress()
                    || address.isSiteLocalAddress()
                    || address.isLinkLocalAddress()
                    || address.isAnyLocalAddress()) {
                return INTRANET_LOCATION;
            }
            // ip2region v2 xdb 仅支持 IPv4
            if (!(address instanceof Inet4Address)) {
                return UNKNOWN_LOCATION;
            }
        } catch (Exception ex) {
            return UNKNOWN_LOCATION;
        }

        ensureInitialized();
        if (searcher == null) {
            return UNKNOWN_LOCATION;
        }
        try {
            String rawRegion = searcher.search(normalized);
            return formatRegion(rawRegion);
        } catch (Exception ex) {
            log.debug("离线解析 IP 归属地失败，ip: {}", normalized, ex);
            return UNKNOWN_LOCATION;
        }
    }

    static String formatRegion(String rawRegion) {
        if (StringUtils.isBlank(rawRegion)) {
            return UNKNOWN_LOCATION;
        }
        String[] parts = rawRegion.split("\\|");
        Set<String> tokens = new LinkedHashSet<>();
        for (String part : parts) {
            String trimmed = part != null ? part.trim() : "";
            if (StringUtils.isNotEmpty(trimmed) && !"0".equals(trimmed)) {
                tokens.add(trimmed);
            }
        }
        if (tokens.isEmpty()) {
            return UNKNOWN_LOCATION;
        }
        List<String> result = new ArrayList<>(tokens);
        return String.join(" ", result);
    }

    private static void ensureInitialized() {
        if (initialized) {
            return;
        }
        synchronized (IpLocationUtils.class) {
            if (initialized) {
                return;
            }
            try {
                ClassPathResource resource = new ClassPathResource(XDB_CLASSPATH);
                if (resource.exists()) {
                    try (InputStream is = resource.getInputStream()) {
                        byte[] cBuff = is.readAllBytes();
                        searcher = Searcher.newWithBuffer(cBuff);
                    }
                } else {
                    log.warn("未找到离线 IP 库资源 {}，登录地点将降级为未知", XDB_CLASSPATH);
                }
            } catch (Exception ex) {
                log.warn("加载离线 IP 库 {} 失败，登录地点将降级为未知", XDB_CLASSPATH, ex);
            } finally {
                initialized = true;
            }
        }
    }

    private static boolean isIpLiteral(String ip) {
        if (StringUtils.isBlank(ip)) {
            return false;
        }
        if (IPV4_PATTERN.matcher(ip).matches()) {
            return true;
        }
        return ip.contains(":") && IPV6_LITERAL_PATTERN.matcher(ip).matches();
    }

    private static String normalizeIp(String raw) {
        String trimmed = raw.trim();
        if (trimmed.startsWith("[") && trimmed.endsWith("]") && trimmed.length() > 2) {
            trimmed = trimmed.substring(1, trimmed.length() - 1);
        }
        return trimmed;
    }
}
