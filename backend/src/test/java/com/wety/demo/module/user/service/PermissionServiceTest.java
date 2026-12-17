package com.wety.demo.module.user.service;

import com.wety.demo.common.constant.GlobalConst;
import com.wety.demo.common.entity.RoleEntity;
import com.wety.demo.common.entity.RoleEntityRepository;
import com.wety.demo.common.entity.RolePermissionLinkEntityRepository;
import com.wety.demo.common.exception.CustomException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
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
}
