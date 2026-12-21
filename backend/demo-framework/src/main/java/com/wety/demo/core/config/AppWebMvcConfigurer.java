package com.wety.demo.core.config;

import com.wety.demo.core.interceptor.ResponseTimeInterceptor;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Spring MVC 基础配置（保留 Spring Boot 自动配置的 Jackson {@code ObjectMapper}）。
 *
 * @author wety
 */
@Component
public class AppWebMvcConfigurer implements WebMvcConfigurer {

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // 仅暴露打包内建的 classpath:/static/ 资源，禁止将本地上传目录 file:static/ 匿名暴露给 Web 访问
        registry.addResourceHandler("/static/**")
                .addResourceLocations("classpath:/static/");
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new ResponseTimeInterceptor());
    }
}
