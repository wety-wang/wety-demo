package com.wety.demo.core.authorization;

import com.wety.demo.core.misc.ScanBasePackageResolver;
import com.wety.demo.common.exception.CustomException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationListener;
import org.springframework.context.event.ContextRefreshedEvent;
import org.springframework.stereotype.Component;

import jakarta.annotation.Resource;

/**
 * Spring 启动完成时扫描 {@link com.wety.demo.core.annotation.LoginOnly} 注解接口路径。
 *
 * @author wety
 */
@Component("LoginOnlyScanListener")
public class LoginOnlyScanListener implements ApplicationListener<ContextRefreshedEvent> {

    private static final Logger log = LoggerFactory.getLogger(LoginOnlyScanListener.class);

    @Resource
    private RequestMappingLoginOnlyScanner requestMappingLoginOnlyScanner;

    @Override
    public void onApplicationEvent(ContextRefreshedEvent event) {
        log.info("LoginOnlyScanListener start");
        try {
            String basePackage = ScanBasePackageResolver.resolveBasePackage(event.getApplicationContext());
            requestMappingLoginOnlyScanner.scanRequestMappingLoginOnlys(basePackage);
        } catch (Exception e) {
            log.error("Error occurred while scanning LoginOnly mappings", e);
            throw new CustomException(e);
        }
        log.info("LoginOnlyScanListener finished");
    }
}
