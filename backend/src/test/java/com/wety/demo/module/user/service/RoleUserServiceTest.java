package com.wety.demo.module.user.service;

import com.wety.demo.common.constant.GlobalConst;
import com.wety.demo.common.entity.AccountEntity;
import com.wety.demo.common.entity.AccountEntityRepository;
import com.wety.demo.common.entity.AccountRoleLinkEntity;
import com.wety.demo.common.entity.AccountRoleLinkEntityRepository;
import com.wety.demo.common.entity.RoleEntity;
import com.wety.demo.common.entity.RoleEntityRepository;
import com.wety.demo.common.exception.CustomException;
import com.wety.demo.common.response.PageResult;
import com.wety.demo.core.datascope.DataScopeChecker;
import com.wety.demo.core.datascope.DataScopeEnum;
import com.wety.demo.module.user.constant.AccountTypeConst;
import com.wety.demo.module.user.dto.RoleUserAddDTO;
import com.wety.demo.module.user.dto.RoleUserDeleteDTO;
import com.wety.demo.module.user.dto.RoleUserPageQueryDTO;
import com.wety.demo.module.user.support.RolePermissionBoundarySupport;
import com.wety.demo.module.user.vo.RoleUserInfoVO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@link RoleUserService} 单元测试。
 */
@ExtendWith(MockitoExtension.class)
class RoleUserServiceTest {

    @Mock
    private AccountEntityRepository accountEntityRepository;

    @Mock
    private RoleEntityRepository roleEntityRepository;

    @Mock
    private AccountRoleLinkEntityRepository accountRoleLinkEntityRepository;

    @Mock
    private PermissionService permissionService;

    @Mock
    private RolePermissionBoundarySupport boundarySupport;

    @Mock
    private DataScopeChecker dataScopeChecker;

    @InjectMocks
    private RoleUserService roleUserService;

    @Test
    void addRoleUser_shouldAllowSelfWithinBoundaryAndRejectCrossDeptOrSuperAdmin() {
        AccountEntity operator = buildAccount("acc-op", "op", "操作员", "dept-1", GlobalConst.NOT, AccountTypeConst.NORMAL);
        RoleEntity role = buildRole("r-1", "角色1", DataScopeEnum.DEPT.getCode());
        when(boundarySupport.requireOperator()).thenReturn(operator);
        when(roleEntityRepository.findByCodeAndDeleted("r-1", GlobalConst.NOT)).thenReturn(Optional.of(role));
        when(boundarySupport.isSuperAdmin(operator)).thenReturn(false);

        // 非超管可将自己添加到边界允许的角色中
        when(accountEntityRepository.findAllByCodeInAndDeleted(Set.of("acc-op"), GlobalConst.NOT))
                .thenReturn(List.of(operator));
        when(accountRoleLinkEntityRepository.existsByRoleCodeAndAccountCode("r-1", "acc-op")).thenReturn(false);

        RoleUserAddDTO selfDto = new RoleUserAddDTO();
        selfDto.setRoleCode("r-1");
        selfDto.setAccountCodes(List.of("acc-op"));
        roleUserService.addRoleUser(selfDto);
        verify(accountRoleLinkEntityRepository).save(any(AccountRoleLinkEntity.class));

        // 不可操作超级管理员账号
        AccountEntity superAdmin = buildAccount("acc-admin", "admin", "超管", "dept-root", GlobalConst.YESI, AccountTypeConst.ADMIN);
        when(boundarySupport.isSuperAdmin(superAdmin)).thenReturn(true);
        when(accountEntityRepository.findAllByCodeInAndDeleted(Set.of("acc-admin"), GlobalConst.NOT))
                .thenReturn(List.of(superAdmin));

        RoleUserAddDTO adminDto = new RoleUserAddDTO();
        adminDto.setRoleCode("r-1");
        adminDto.setAccountCodes(List.of("acc-admin"));
        CustomException adminEx = assertThrows(CustomException.class, () -> roleUserService.addRoleUser(adminDto));
        assertTrue(adminEx.getMessage().contains("超级管理员"));

        // 不可操作超出自身数据权限范围的跨部门用户
        AccountEntity otherUser = buildAccount("acc-other", "other", "跨部门用户", "dept-2", GlobalConst.NOT, AccountTypeConst.NORMAL);
        when(accountEntityRepository.findAllByCodeInAndDeleted(Set.of("acc-other"), GlobalConst.NOT))
                .thenReturn(List.of(otherUser));
        doThrow(new CustomException("无权操作该数据", 402)).when(dataScopeChecker).assertAccessible("dept-2", "acc-other");

        RoleUserAddDTO crossDeptDto = new RoleUserAddDTO();
        crossDeptDto.setRoleCode("r-1");
        crossDeptDto.setAccountCodes(List.of("acc-other"));
        assertThrows(CustomException.class, () -> roleUserService.addRoleUser(crossDeptDto));
    }

    @Test
    void deleteRoleUser_shouldAllowSelfRemovalWithinBoundaryAndRejectUnmanageableRole() {
        AccountEntity operator = buildAccount("acc-op", "op", "操作员", "dept-1", GlobalConst.NOT, AccountTypeConst.NORMAL);
        RoleEntity role = buildRole("r-1", "角色1", DataScopeEnum.DEPT.getCode());
        when(boundarySupport.requireOperator()).thenReturn(operator);
        when(roleEntityRepository.findByCodeAndDeleted("r-1", GlobalConst.NOT)).thenReturn(Optional.of(role));
        when(boundarySupport.isSuperAdmin(operator)).thenReturn(false);
        when(accountEntityRepository.findByCodeAndDeleted("acc-op", GlobalConst.NOT))
                .thenReturn(Optional.of(operator));

        RoleUserDeleteDTO dto = new RoleUserDeleteDTO();
        dto.setRoleCode("r-1");
        dto.setAccountCode("acc-op");

        roleUserService.deleteRoleUser(dto);
        verify(accountRoleLinkEntityRepository).deleteByRoleCodeAndAccountCode("r-1", "acc-op");
        verify(permissionService).evictAccountPermission("acc-op");

        // 超出自身权限范围的角色仍不允许移除
        RoleEntity highRole = buildRole("r-high", "高权角色", DataScopeEnum.ALL.getCode());
        when(roleEntityRepository.findByCodeAndDeleted("r-high", GlobalConst.NOT)).thenReturn(Optional.of(highRole));
        doThrow(new CustomException("无权操作超出自身数据权限范围的角色: 高权角色"))
                .when(boundarySupport).assertRoleManageable(operator, highRole);

        RoleUserDeleteDTO highDto = new RoleUserDeleteDTO();
        highDto.setRoleCode("r-high");
        highDto.setAccountCode("acc-op");
        assertThrows(CustomException.class, () -> roleUserService.deleteRoleUser(highDto));
    }

    @Test
    void listPageable_shouldPopulateUserNameAndLoginName() {
        AccountEntity user = buildAccount("acc-1", "test", "测试用户", "dept-1", GlobalConst.NOT, AccountTypeConst.NORMAL);
        RoleEntity role = buildRole("r-1", "测试", DataScopeEnum.DEPT.getCode());
        AccountRoleLinkEntity link = new AccountRoleLinkEntity();
        link.setAccountCode("acc-1");
        link.setRoleCode("r-1");

        when(accountRoleLinkEntityRepository.findDistinctAccountCodesByRoleCode("r-1"))
                .thenReturn(List.of("acc-1"));
        when(accountEntityRepository.findAllByCodeInAndDeleted(List.of("acc-1"), GlobalConst.NOT))
                .thenReturn(List.of(user));
        when(roleEntityRepository.findByCodeAndDeleted("r-1", GlobalConst.NOT))
                .thenReturn(Optional.of(role));
        when(accountRoleLinkEntityRepository.findAllByRoleCodeAndAccountCodeIn(any(), any(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(link)));

        RoleUserPageQueryDTO query = new RoleUserPageQueryDTO();
        query.setRoleCode("r-1");
        query.setPageNumber(1);
        query.setPageSize(10);
        PageResult<RoleUserInfoVO> page = roleUserService.listPageable(query);

        assertEquals(1, page.getContent().size());
        assertEquals("测试用户", page.getContent().get(0).getAccountName());
        assertEquals("test", page.getContent().get(0).getLoginName());
    }

    private AccountEntity buildAccount(String code, String loginName, String userName,
                                       String deptCode, Integer superAdmin, String type) {
        AccountEntity acc = new AccountEntity();
        acc.setCode(code);
        acc.setLoginName(loginName);
        acc.setUserName(userName);
        acc.setPrimaryDeptCode(deptCode);
        acc.setSuperAdmin(superAdmin);
        acc.setType(type);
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
