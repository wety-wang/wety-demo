package com.wety.demo.core.filter;

import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.filter.CorsFilter;

import java.util.Arrays;
import java.util.List;

/**
 * Servlet 过滤器链顺序与路径映射配置。
 *
 * <p>执行顺序：{@link AppThreadLocalCleanFilter} (HIGHEST_PRECEDENCE, {@code /*})
 * -&gt; {@link ClientIpSyncFilter} (0) -&gt; {@link AuthenticationFilter} (1) -&gt; {@link AuthorizationFilter} (2)。</p>
 *
 * @author wety
 */
@Configuration
public class FilterConfig {

    @Value("${application.filter.pattern:/bac/*}")
    private String[] allUrlPatterns;

    @Bean
    public FilterRegistrationBean<AppThreadLocalCleanFilter> appThreadLocalCleanFilterRegistration(
            AppThreadLocalCleanFilter appThreadLocalCleanFilter) {
        FilterRegistrationBean<AppThreadLocalCleanFilter> filterRegistrationBean = new FilterRegistrationBean<>();
        filterRegistrationBean.setFilter(appThreadLocalCleanFilter);
        filterRegistrationBean.addUrlPatterns("/*");
        filterRegistrationBean.setOrder(Ordered.HIGHEST_PRECEDENCE);
        return filterRegistrationBean;
    }

    /**
     * 前置跨域过滤器：必须在 {@link AuthenticationFilter} 之前执行，确保浏览器 OPTIONS 预检请求正常放行。
     */
    @Bean
    @ConditionalOnProperty(name = "application.cors.enabled", havingValue = "true")
    public FilterRegistrationBean<CorsFilter> corsFilterRegistration(
            @Value("${application.cors.allowed-origin-patterns:*}") String allowedOriginPatterns,
            @Value("${application.cors.allowed-methods:GET,POST,OPTIONS}") String allowedMethods,
            @Value("${application.cors.allowed-headers:*}") String allowedHeaders,
            @Value("${application.cors.allow-credentials:true}") boolean allowCredentials,
            @Value("${application.cors.max-age:3600}") long maxAge) {
        CorsConfiguration config = new CorsConfiguration();
        splitCsv(allowedOriginPatterns).forEach(config::addAllowedOriginPattern);
        splitCsv(allowedMethods).forEach(config::addAllowedMethod);
        splitCsv(allowedHeaders).forEach(config::addAllowedHeader);
        config.setAllowCredentials(allowCredentials);
        config.setMaxAge(Math.max(maxAge, 0L));

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);

        FilterRegistrationBean<CorsFilter> registrationBean = new FilterRegistrationBean<>(new CorsFilter(source));
        registrationBean.addUrlPatterns("/*");
        registrationBean.setOrder(Ordered.HIGHEST_PRECEDENCE + 1);
        return registrationBean;
    }

    private List<String> splitCsv(String raw) {
        if (StringUtils.isBlank(raw)) {
            return List.of();
        }
        return Arrays.stream(raw.split(","))
                .map(String::trim)
                .filter(StringUtils::isNotBlank)
                .toList();
    }

    @Bean
    public FilterRegistrationBean<ClientIpSyncFilter> clientIpSyncFilterRegistration(
            ClientIpSyncFilter clientIpSyncFilter) {
        FilterRegistrationBean<ClientIpSyncFilter> filterRegistrationBean = new FilterRegistrationBean<>();
        filterRegistrationBean.setFilter(clientIpSyncFilter);
        filterRegistrationBean.addUrlPatterns(allUrlPatterns);
        filterRegistrationBean.setOrder(0);
        return filterRegistrationBean;
    }

    @Bean
    @ConditionalOnBean(AuthenticationFilter.class)
    public FilterRegistrationBean<AuthenticationFilter> authenticationFilterRegistration(
            AuthenticationFilter authenticationFilter) {
        FilterRegistrationBean<AuthenticationFilter> filterRegistrationBean = new FilterRegistrationBean<>();
        filterRegistrationBean.setFilter(authenticationFilter);
        filterRegistrationBean.addUrlPatterns(allUrlPatterns);
        filterRegistrationBean.setOrder(1);
        return filterRegistrationBean;
    }

    @Bean
    @ConditionalOnBean(AuthorizationFilter.class)
    public FilterRegistrationBean<AuthorizationFilter> authorizationFilterRegistration(
            AuthorizationFilter authorizationFilter) {
        FilterRegistrationBean<AuthorizationFilter> filterRegistrationBean = new FilterRegistrationBean<>();
        filterRegistrationBean.setFilter(authorizationFilter);
        filterRegistrationBean.addUrlPatterns(allUrlPatterns);
        filterRegistrationBean.setOrder(2);
        return filterRegistrationBean;
    }
}
