package com.wety.demo.core.misc;

import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ApplicationContext;

import java.util.Map;

/**
 * 动态解析 Spring Boot 启动类所在的根包名。
 *
 * <p>使框架层扫描监听器无需编译期反向依赖启动模块中的具体 {@code Application} 类。</p>
 */
public final class ScanBasePackageResolver {

    /** 默认兜底根包名。 */
    public static final String DEFAULT_BASE_PACKAGE = "com.wety.demo";

    private ScanBasePackageResolver() {
    }

    /**
     * 从 {@link ApplicationContext} 中提取标注了 {@link SpringBootApplication} 的主类包名；
     * 若未检测到主类（例如局部切片测试环境），回退返回 {@link #DEFAULT_BASE_PACKAGE}。
     *
     * @param applicationContext Spring 应用上下文
     * @return 根包名
     */
    public static String resolveBasePackage(ApplicationContext applicationContext) {
        if (applicationContext == null) {
            return DEFAULT_BASE_PACKAGE;
        }
        Map<String, Object> candidates = applicationContext.getBeansWithAnnotation(SpringBootApplication.class);
        for (Object bean : candidates.values()) {
            if (bean != null) {
                Package pkg = bean.getClass().getPackage();
                if (pkg != null && !pkg.getName().isEmpty()) {
                    return pkg.getName();
                }
            }
        }
        return DEFAULT_BASE_PACKAGE;
    }
}
