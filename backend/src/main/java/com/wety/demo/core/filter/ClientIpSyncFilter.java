package com.wety.demo.core.filter;

import com.wety.demo.common.util.HttpServletRequestUtil;
import com.wety.demo.core.misc.AppThreadLocal;
import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;

/**
 * Synchronizing client ip address to thread-local variable.
 *
 * @author wety
 */
@Component
public class ClientIpSyncFilter extends AbstractFilter implements Filter {

    private List<String> trustedProxies = HttpServletRequestUtil.DEFAULT_TRUSTED_PROXIES;

    @Value("${application.security.trusted-proxies:127.0.0.1,::1,0:0:0:0:0:0:0:1,10.0.0.0/8,172.16.0.0/12,192.168.0.0/16}")
    public void setTrustedProxies(String trustedProxiesConfig) {
        if (StringUtils.isBlank(trustedProxiesConfig)) {
            this.trustedProxies = List.of();
            return;
        }
        this.trustedProxies = Arrays.stream(trustedProxiesConfig.split(","))
                .map(String::trim)
                .filter(StringUtils::isNotBlank)
                .toList();
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
          throws IOException, ServletException {
        AppThreadLocal.getInstance().setClientIp(
                HttpServletRequestUtil.getClientIpAddr((HttpServletRequest) request, trustedProxies)
        );
        chain.doFilter(request, response);
    }

}
