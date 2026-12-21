package com.wety.demo.core.filter;

import com.wety.demo.common.constant.GlobalReturnCodeEnum;
import com.wety.demo.common.entity.AccountEntity;
import com.wety.demo.core.authorization.AuthorizationChecker;
import com.wety.demo.core.misc.AppThreadLocal;
import jakarta.annotation.Resource;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * 鉴权拦截器，针对受保护请求执行角色菜单权限校验。
 *
 * @author wety
 */
@Component
@ConditionalOnProperty(name = "application.authorization.switch", havingValue = "true")
public class AuthorizationFilter extends AbstractFilter {

    private static final Logger log = LoggerFactory.getLogger(AuthorizationFilter.class);

    @Resource
    private AuthorizationChecker authorizationChecker;

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest httpRequest = (HttpServletRequest) request;
        boolean hasPermission = authorizationChecker.hasPermission(httpRequest, (HttpServletResponse) response);

        if (hasPermission) {
            chain.doFilter(request, response);
            return;
        }

        AccountEntity currentAccount = AppThreadLocal.getInstance().getCurrentAccount();
        String loginName = currentAccount != null ? currentAccount.getLoginName() : "anonymous";
        String path = httpRequest.getServletPath().replaceAll("/+", "/");
        log.warn("用户 [{}] 权限不足，拒绝访问: {}", loginName, path);
        renderFailure(GlobalReturnCodeEnum.ACCESS_DENIED, response);
    }
}
