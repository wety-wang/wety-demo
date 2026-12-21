package com.wety.demo.common.sensitive;

import com.fasterxml.jackson.annotation.JacksonAnnotationsInside;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Jackson 响应字段自动脱敏注解。
 *
 * <p>标注于 VO 字符串字段上，在序列化为 JSON 响应时按 {@link SensitiveType} 自动掩码；
 * 当当前请求线程通过 {@link SensitiveContext#skipMasking()} 显式放行（如授权编辑回显）时输出原文。</p>
 *
 * @author wety
 */
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
@JacksonAnnotationsInside
@JsonSerialize(using = SensitiveJsonSerializer.class)
public @interface Sensitive {

    /**
     * 脱敏规则类型。
     *
     * @return 脱敏策略
     */
    SensitiveType type();
}
