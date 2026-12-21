package com.wety.demo.core.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 校验字符串不包含 HTML 标签、危险脚本协议或内联事件处理器（防范 XSS 注入）。
 *
 * <p>适用于标题、姓名、名称、备注等纯文本输入字段；保留普通数学符号（如 {@code <} / {@code >}）的正常使用，
 * 仅拦截可解析为标签、事件属性或脚本伪协议的内容。</p>
 */
@Documented
@Constraint(validatedBy = NoHtmlValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
public @interface NoHtml {

    String message() default "输入内容不能包含 HTML 标签或脚本代码";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
