package com.wety.demo.module.user.service;

import com.wety.demo.common.constant.GlobalConst;
import com.wety.demo.common.entity.AccountEntity;
import com.wety.demo.common.entity.AccountRoleLinkEntityRepository;
import com.wety.demo.common.entity.RoleEntity;
import com.wety.demo.common.entity.RoleEntityRepository;
import com.wety.demo.common.entity.RolePermissionLinkEntityRepository;
import com.wety.demo.common.exception.CustomException;
import com.wety.demo.core.config.CacheConfiguration;
import com.wety.demo.core.misc.AppThreadLocal;
import com.wety.demo.module.user.constant.AccountTypeConst;
import com.wety.demo.module.user.support.RolePermissionBoundarySupport;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@link PermissionService} 单元测试。
 */
@ExtendWith(MockitoExtension.class)
class PermissionServiceTest {

    @Mock
    private RolePermissionLinkEntityRepository rolePermissionLinkEntityRepository;

    @Mock
    private RoleEntityRepository roleEntityRepository;

    @Mock
    private RoleService roleService;

    @Mock
    private AccountRoleLinkEntityRepository accountRoleLinkEntityRepository;

    @InjectMocks
    private PermissionService permissionService;

    @Test
    void saveRolePermissions_shouldRejectMissingRole() {
        when(roleEntityRepository.findByCodeAndDeleted("missing-role", GlobalConst.NOT))
                .thenReturn(Optional.empty());

        assertThrows(CustomException.class,
                () -> permissionService.saveRolePermissions("missing-role", null));
        verify(rolePermissionLinkEntityRepository, never()).deleteByRoleCode(any());
    }

    @Test
    void saveRolePermissions_shouldClearPermissionsWhenListIsNull() {
        RoleEntity role = new RoleEntity();
        role.setCode("r-1");
        when(roleEntityRepository.findByCodeAndDeleted("r-1", GlobalConst.NOT))
                .thenReturn(Optional.of(role));

        permissionService.saveRolePermissions("r-1", null);

        verify(rolePermissionLinkEntityRepository).deleteByRoleCode("r-1");
        verify(rolePermissionLinkEntityRepository).flush();
        verify(rolePermissionLinkEntityRepository, never()).save(any());
    }

    @Test
    void listAccountPermission_shouldCacheAndEvictWhenRolePermissionsUpdated() {
        ConcurrentMapCacheManager cacheManager = new ConcurrentMapCacheManager(CacheConfiguration.CACHE_ACCOUNT_PERMISSION);
        ReflectionTestUtils.setField(permissionService, "cacheManager", cacheManager);

        AccountEntity normalUser = new AccountEntity();
        normalUser.setCode("acc-normal");
        normalUser.setType(AccountTypeConst.NORMAL);
        normalUser.setSuperAdmin(GlobalConst.NOT);

        when(roleService.listAllRoleCode("acc-normal")).thenReturn(List.of("r-1"));
        when(rolePermissionLinkEntityRepository.findPermissionCodesByRoleCodeIn(List.of("r-1")))
                .thenReturn(List.of("101-01-01", "101-01-01"));

        // 首次查询走数据库，第二次应命中缓存不再查库
        List<String> first = permissionService.listAccountPermission(normalUser);
        List<String> second = permissionService.listAccountPermission(normalUser);
        assertEquals(List.of("101-01-01"), first);
        assertEquals(List.of("101-01-01"), second);
        verify(roleService, times(1)).listAllRoleCode("acc-normal");

        // 修改角色权限后应主动淘汰关联账号权限缓存
        RoleEntity role = new RoleEntity();
        role.setCode("r-1");
        when(roleEntityRepository.findByCodeAndDeleted("r-1", GlobalConst.NOT)).thenReturn(Optional.of(role));
        when(accountRoleLinkEntityRepository.findDistinctAccountCodesByRoleCode("r-1"))
                .thenReturn(List.of("acc-normal"));

        permissionService.saveRolePermissions("r-1", null);

        permissionService.listAccountPermission(normalUser);
        verify(roleService, times(2)).listAllRoleCode("acc-normal");
    }

    @AfterEach
    void tearDown() {
        AppThreadLocal.getInstance().removeBinding();
    }

    @Test
    void saveRolePermissions_shouldRejectPrivilegeEscalationWhenBoundaryConfigured() {
        RolePermissionBoundarySupport boundary = mock(RolePermissionBoundarySupport.class);
        ReflectionTestUtils.setField(permissionService, "boundarySupport", boundary);

        AccountEntity operator = new AccountEntity();
        operator.setCode("acc-op");
        operator.setType(AccountTypeConst.NORMAL);
        operator.setSuperAdmin(GlobalConst.NOT);

        RoleEntity role = new RoleEntity();
        role.setCode("r-1");
        when(roleEntityRepository.findByCodeAndDeleted("r-1", GlobalConst.NOT)).thenReturn(Optional.of(role));
        when(boundary.requireOperator()).thenReturn(operator);
        doThrow(new CustomException("无权操作超出自身功能权限的角色: r-1"))
                .when(boundary).assertRoleManageable(operator, role);

        assertThrows(CustomException.class,
                () -> permissionService.saveRolePermissions("r-1", List.of("101-03-02")));
        verify(rolePermissionLinkEntityRepository, never()).deleteByRoleCode(any());
    }
}
