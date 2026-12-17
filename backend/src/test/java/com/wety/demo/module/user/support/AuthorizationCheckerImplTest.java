package com.wety.demo.module.user.support;

import com.wety.demo.common.constant.GlobalConst;
import com.wety.demo.common.entity.AccountEntity;
import com.wety.demo.core.annotation.PermissionHolder;
import com.wety.demo.core.authentication.NoLoginCache;
import com.wety.demo.core.authorization.LoginOnlyCache;
import com.wety.demo.core.authorization.PermissionCache;
import com.wety.demo.core.misc.AppThreadLocal;
import com.wety.demo.module.user.constant.AccountTypeConst;
import com.wety.demo.module.user.service.PermissionService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

/**
 * {@link AuthorizationCheckerImpl} 单元测试（验证 Fail-Closed、@LoginOnly 与权限依赖校验）。
 */
@ExtendWith(MockitoExtension.class)
class AuthorizationCheckerImplTest {

    @Mock
    private PermissionService permissionService;

    @InjectMocks
    private AuthorizationCheckerImpl authorizationChecker;

    @BeforeEach
    void setUp() {
        NoLoginCache.setRequestMappingNoLoginList(List.of("/bac/common/login"));
        LoginOnlyCache.setRequestMappingLoginOnlySet(List.of("/bac/common/queryAccount"));

        PermissionHolder holder = new PermissionHolder();
        holder.setCode("101-03-01");
        holder.setName("查看用户");
        PermissionCache.setRequestMappingPermissionMapping(Map.of("/bac/org/user/listPageable", holder));
        PermissionCache.setPermissionCodePermissionMap(Map.of("101-03-01", holder));
    }

    @AfterEach
    void tearDown() {
        AppThreadLocal.getInstance().removeBinding();
        NoLoginCache.setRequestMappingNoLoginList(Collections.emptyList());
        LoginOnlyCache.setRequestMappingLoginOnlySet(Collections.emptyList());
        PermissionCache.setRequestMappingPermissionMapping(Collections.emptyMap());
        PermissionCache.setPermissionCodePermissionMap(Collections.emptyMap());
    }

    @Test
    void hasPermission_shouldAllowNoLoginAndLoginOnlyPaths() {
        MockHttpServletResponse res = new MockHttpServletResponse();
        assertTrue(authorizationChecker.hasPermission(buildRequest("POST", "/bac/common/login"), res));
        assertTrue(authorizationChecker.hasPermission(buildRequest("POST", "/bac/common/queryAccount"), res));
    }

    @Test
    void hasPermission_shouldFailClosedForUnmappedPath() {
        AccountEntity user = buildUser("acc-1", GlobalConst.NOT, AccountTypeConst.NORMAL);
        AppThreadLocal.getInstance().putCurrentAccount(user);

        MockHttpServletRequest req = buildRequest("GET", "/bac/unknown/secret");
        assertFalse(authorizationChecker.hasPermission(req, new MockHttpServletResponse()));
    }

    @Test
    void hasPermission_shouldCheckPermissionFromThreadLocalAccount() {
        AccountEntity user = buildUser("acc-1", GlobalConst.NOT, AccountTypeConst.NORMAL);
        AppThreadLocal.getInstance().putCurrentAccount(user);

        MockHttpServletRequest req = buildRequest("POST", "/bac/org/user/listPageable");

        when(permissionService.listAccountPermission(user)).thenReturn(List.of("101-01-01"));
        assertFalse(authorizationChecker.hasPermission(req, new MockHttpServletResponse()));

        when(permissionService.listAccountPermission(user)).thenReturn(List.of("101-03-01"));
        assertTrue(authorizationChecker.hasPermission(req, new MockHttpServletResponse()));
    }

    private MockHttpServletRequest buildRequest(String method, String path) {
        MockHttpServletRequest req = new MockHttpServletRequest(method, path);
        req.setServletPath(path);
        return req;
    }

    private AccountEntity buildUser(String code, Integer superAdmin, String type) {
        AccountEntity account = new AccountEntity();
        account.setCode(code);
        account.setSuperAdmin(superAdmin);
        account.setType(type);
        account.setDeleted(GlobalConst.NOT);
        account.setDisabled(GlobalConst.NOT);
        return account;
    }
}
