package com.wety.demo.core.filter;

import com.wety.demo.common.sensitive.SensitiveContext;
import com.wety.demo.core.misc.AppThreadLocal;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * 最外层请求上下文初始化与清理过滤器。
 *
 * <p>负责生成或透传 {@code X-Request-Id} 作为全链路 {@code traceId}，写入 {@link MDC}、
 * {@link AppThreadLocal} 与响应头，并在 {@code finally} 中彻底清理线程上下文，防止线程池复用导致跨用户串号或内存泄漏。</p>
 *
 * @author wety
 */
@Component
public class AppThreadLocalCleanFilter extends AbstractFilter {

    /** 请求头 / 响应头追踪标识名。 */
    public static final String REQUEST_ID_HEADER = "X-Request-Id";

    /** MDC 中的 traceId 键名。 */
    public static final String MDC_TRACE_ID_KEY = "traceId";

    /** 允许外部透传的 X-Request-Id 格式，防止日志注入或异常超长值。 */
    private static final Pattern SAFE_TRACE_ID_PATTERN = Pattern.compile("^[a-zA-Z0-9_-]{1,64}$");

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest httpRequest = (HttpServletRequest) request;
        HttpServletResponse httpResponse = (HttpServletResponse) response;
        String traceId = resolveTraceId(httpRequest);
        MDC.put(MDC_TRACE_ID_KEY, traceId);
        AppThreadLocal.getInstance().setTraceId(traceId);
        httpResponse.setHeader(REQUEST_ID_HEADER, traceId);
        try {
            chain.doFilter(request, response);
        } finally {
            SensitiveContext.clear();
            AppThreadLocal.getInstance().removeBinding();
            MDC.remove(MDC_TRACE_ID_KEY);
        }
    }

    /**
     * 解析或生成安全的全链路追踪 ID。
     *
     * @param request HTTP 请求
     * @return 追踪 ID
     */
    private String resolveTraceId(HttpServletRequest request) {
        String incoming = request.getHeader(REQUEST_ID_HEADER);
        if (StringUtils.isNotBlank(incoming)) {
            String trimmed = incoming.trim();
            if (SAFE_TRACE_ID_PATTERN.matcher(trimmed).matches()) {
                return trimmed;
            }
        }
        return UUID.randomUUID().toString().replace("-", "");
    }
}
