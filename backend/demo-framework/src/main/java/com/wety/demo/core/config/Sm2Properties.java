package com.wety.demo.core.config;

import com.wety.demo.common.util.SM2Utils;
import jakarta.annotation.PostConstruct;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import java.util.Arrays;

/**
 * SM2 国密加解密配置属性绑定与启动校验。
 *
 * @author wety
 */
@Component
@ConfigurationProperties(prefix = "application.security.sm2")
public class Sm2Properties {

    private static final Logger log = LoggerFactory.getLogger(Sm2Properties.class);

    /** SM2 公钥（非压缩点，带 04 前缀）。 */
    private String publicKey;

    /** SM2 私钥（64 位十六进制标量）。 */
    private String privateKey;

    private final Environment environment;

    public Sm2Properties(Environment environment) {
        this.environment = environment;
    }

    @PostConstruct
    public void init() {
        boolean isProd = Arrays.asList(environment.getActiveProfiles()).contains("prod");
        if (isProd && (StringUtils.isBlank(publicKey) || StringUtils.isBlank(privateKey))) {
            log.warn("生产环境未配置 SM2_PUBLIC_KEY 或 SM2_PRIVATE_KEY，登录与改密加密功能将不可用，请立即通过环境变量注入！");
            return;
        }
        if (isProd && (SM2Utils.PUBLIC_KEY.equalsIgnoreCase(StringUtils.trimToEmpty(publicKey))
                || SM2Utils.PRIVATE_KEY.equalsIgnoreCase(StringUtils.trimToEmpty(privateKey)))) {
            log.warn("生产环境检测到正在使用默认开发 SM2 密钥对，存在私钥泄露风险，请立即替换为独立密钥！");
        }
        SM2Utils.configureKeys(publicKey, privateKey);
    }

    public String getPublicKey() {
        return publicKey;
    }

    public void setPublicKey(String publicKey) {
        this.publicKey = publicKey;
    }

    public String getPrivateKey() {
        return privateKey;
    }

    public void setPrivateKey(String privateKey) {
        this.privateKey = privateKey;
    }
}
