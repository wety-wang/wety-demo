package com.wety.demo.core.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 仅需登录认证即可访问的接口标记注解（无需分配细粒度角色菜单权限）。
 *
 * <p>配合 Fail-Closed 授权策略使用：未标注 {@link NoLogin}、{@link LoginOnly} 或 {@link Permission}
 * 的受控接口将被默认拒绝访问。</p>
 *
 * @author wety
 */
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface LoginOnly {
}
