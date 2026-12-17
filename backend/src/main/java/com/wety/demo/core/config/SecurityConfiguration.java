package com.wety.demo.core.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * 核心安全组件配置（密码编码器等）。
 *
 * @author wety
 */
@Configuration
public class SecurityConfiguration {

    /**
     * 全局复用的 BCrypt 密码编码器。
     *
     * @return PasswordEncoder 实例
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
