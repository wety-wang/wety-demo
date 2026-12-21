package com.wety.demo.core.authentication;

import jakarta.servlet.http.HttpServletRequest;
import org.apache.commons.lang3.StringUtils;

/**
 * 请求认证凭据（Bearer Token）提取工具。
 */
public final class AuthenticationTokenResolver {

    /** 认证请求头名称。 */
    public static final String AUTHORIZATION_HEADER = "Authorization";

    private static final String BEARER_PREFIX = "Bearer ";

    private AuthenticationTokenResolver() {
    }

    /**
     * 从 {@code Authorization} 请求头提取 Token（兼容 {@code Bearer <token>} 与裸 Token）。
     *
     * @param request HTTP 请求
     * @return 提取到的 Token，缺失时返回 {@code null}
     */
    public static String resolveToken(HttpServletRequest request) {
        if (request == null) {
            return null;
        }
        String header = request.getHeader(AUTHORIZATION_HEADER);
        if (StringUtils.isBlank(header)) {
            return null;
        }
        String trimmed = header.trim();
        if (trimmed.length() > BEARER_PREFIX.length()
                && trimmed.regionMatches(true, 0, BEARER_PREFIX, 0, BEARER_PREFIX.length())) {
            String token = trimmed.substring(BEARER_PREFIX.length()).trim();
            return StringUtils.isBlank(token) ? null : token;
        }
        return trimmed;
    }
}
