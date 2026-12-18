package com.wety.demo.module.user.service;

import com.wety.demo.common.constant.GlobalConst;
import com.wety.demo.common.dto.CodeNameDTO;
import com.wety.demo.common.entity.AccountEntity;
import com.wety.demo.common.entity.AccountRoleLinkEntityRepository;
import com.wety.demo.common.entity.DeptEntity;
import com.wety.demo.common.entity.DeptEntityRepository;
import com.wety.demo.common.entity.RoleDeptLinkEntityRepository;
import com.wety.demo.common.entity.RoleEntity;
import com.wety.demo.common.entity.RoleEntityRepository;
import com.wety.demo.common.entity.RolePermissionLinkEntityRepository;
import com.wety.demo.common.exception.CustomException;
import com.wety.demo.core.datascope.DataScopeEnum;
import com.wety.demo.core.misc.AppThreadLocal;
import com.wety.demo.module.user.constant.AccountTypeConst;
import com.wety.demo.module.user.dto.RoleAddDTO;
import com.wety.demo.module.user.dto.RoleDataScopeUpdateDTO;
import com.wety.demo.module.user.support.RolePermissionBoundarySupport;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@link RoleService} 单元测试。
 */
@ExtendWith(MockitoExtension.class)
class RoleServiceTest {

    @Mock
    private RoleEntityRepository roleEntityRepository;

    @Mock
    private AccountRoleLinkEntityRepository roleLinkEntityRepository;

    @Mock
    private RolePermissionLinkEntityRepository rolePermissionLinkEntityRepository;

    @Mock
    private RoleDeptLinkEntityRepository roleDeptLinkEntityRepository;

    @Mock
    private DeptEntityRepository deptEntityRepository;

    @Mock
    private RolePermissionBoundarySupport boundarySupport;

    @InjectMocks
    private RoleService roleService;

    @AfterEach
    void tearDown() {
        AppThreadLocal.getInstance().removeBinding();
    }

    @Test
    void add_shouldRejectDataScopeExceedingOperatorAuthority() {
        AccountEntity operator = buildNormalAccount("acc-op");
        when(boundarySupport.requireOperator()).thenReturn(operator);
        when(roleEntityRepository.existsByNameAndDeleted("高权限角色", GlobalConst.NOT)).thenReturn(false);
        doThrow(new CustomException("无权设置超出自身数据权限范围的配置"))
                .when(boundarySupport).assertDataScopeWithinOperator(operator, DataScopeEnum.ALL.getCode(), List.of());

        RoleAddDTO dto = new RoleAddDTO();
        dto.setName("高权限角色");
        dto.setDataScope(DataScopeEnum.ALL.getCode());

        assertThrows(CustomException.class, () -> roleService.add(dto));
        verify(roleEntityRepository, never()).save(any());
    }

    @Test
    void updateDataScope_shouldRejectOutOfScopeRoleOrDepts() {
        AccountEntity operator = buildNormalAccount("acc-op");
        RoleEntity role = buildRole("r-1", "测试角色", DataScopeEnum.SELF.getCode());
        when(boundarySupport.requireOperator()).thenReturn(operator);
        when(roleEntityRepository.findByCodeAndDeleted("r-1", GlobalConst.NOT)).thenReturn(Optional.of(role));
        DeptEntity deptOther = new DeptEntity();
        deptOther.setCode("dept-other");
        when(deptEntityRepository.findAllByCodeInAndDeleted(Set.of("dept-other"), GlobalConst.NOT))
                .thenReturn(List.of(deptOther));
        doThrow(new CustomException("无权设置超出自身数据权限范围的配置"))
                .when(boundarySupport).assertDataScopeWithinOperator(
                        operator, DataScopeEnum.CUSTOM.getCode(), List.of("dept-other"));

        RoleDataScopeUpdateDTO dto = new RoleDataScopeUpdateDTO();
        dto.setRoleCode("r-1");
        dto.setDataScope(DataScopeEnum.CUSTOM.getCode());
        dto.setDeptCodes(List.of("dept-other"));

        assertThrows(CustomException.class, () -> roleService.updateDataScope(dto));
        verify(roleDeptLinkEntityRepository, never()).saveAll(any());
    }

    @Test
    void delete_shouldRejectHigherAuthorityRole() {
        AccountEntity operator = buildNormalAccount("acc-op");
        RoleEntity highRole = buildRole("r-high", "系统角色", DataScopeEnum.ALL.getCode());
        when(boundarySupport.requireOperator()).thenReturn(operator);
        when(roleEntityRepository.findByCodeAndDeleted("r-high", GlobalConst.NOT)).thenReturn(Optional.of(highRole));
        doThrow(new CustomException("无权操作超出自身数据权限范围的角色: 系统角色"))
                .when(boundarySupport).assertRoleManageable(operator, highRole);

        assertThrows(CustomException.class, () -> roleService.delete("r-high"));
        verify(roleEntityRepository, never()).save(any());
    }

    @Test
    @SuppressWarnings("unchecked")
    void listAll_shouldFilterOutUnmanageableRoles() {
        AccountEntity operator = buildNormalAccount("acc-op");
        AppThreadLocal.getInstance().putCurrentAccount(operator);

        RoleEntity r1 = buildRole("r-1", "可控角色", DataScopeEnum.SELF.getCode());
        RoleEntity r2 = buildRole("r-2", "不可控角色", DataScopeEnum.ALL.getCode());
        when(roleEntityRepository.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(r1, r2)));
        when(boundarySupport.filterManageableRoles(operator, List.of(r1, r2)))
                .thenReturn(List.of(r1));

        List<CodeNameDTO> result = roleService.listAll();
        assertEquals(1, result.size());
        assertEquals("r-1", result.get(0).getCode());
    }

    private AccountEntity buildNormalAccount(String code) {
        AccountEntity acc = new AccountEntity();
        acc.setCode(code);
        acc.setType(AccountTypeConst.NORMAL);
        acc.setSuperAdmin(GlobalConst.NOT);
        acc.setDeleted(GlobalConst.NOT);
        acc.setDisabled(GlobalConst.NOT);
        return acc;
    }

    private RoleEntity buildRole(String code, String name, int scope) {
        RoleEntity role = new RoleEntity();
        role.setCode(code);
        role.setName(name);
        role.setDataScope(scope);
        role.setDeleted(GlobalConst.NOT);
        return role;
    }
}
