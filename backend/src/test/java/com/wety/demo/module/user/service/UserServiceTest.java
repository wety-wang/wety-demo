package com.wety.demo.module.user.service;

import com.wety.demo.common.constant.GlobalConst;
import com.wety.demo.common.dto.CodeNameDTO;
import com.wety.demo.common.entity.AccountEntity;
import com.wety.demo.common.entity.AccountEntityRepository;
import com.wety.demo.common.entity.AccountRoleLinkEntityRepository;
import com.wety.demo.common.entity.DeptEntity;
import com.wety.demo.common.entity.DeptEntityRepository;
import com.wety.demo.common.entity.RoleEntity;
import com.wety.demo.common.entity.RoleEntityRepository;
import com.wety.demo.core.datascope.DataScopeContext;
import com.wety.demo.core.datascope.DataScopeEnum;
import com.wety.demo.core.datascope.DataScopeResolver;
import com.wety.demo.core.misc.AppThreadLocal;
import com.wety.demo.module.user.constant.AccountTypeConst;
import com.wety.demo.module.user.support.RolePermissionBoundarySupport;
import com.wety.demo.module.user.vo.AccountDetailVO;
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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * {@link UserService} 单元测试。
 */
@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private PermissionService permissionService;

    @Mock
    private AccountEntityRepository accountEntityRepository;

    @Mock
    private DeptEntityRepository deptEntityRepository;

    @Mock
    private DataScopeResolver dataScopeResolver;

    @Mock
    private AccountRoleLinkEntityRepository accountRoleLinkEntityRepository;

    @Mock
    private RoleEntityRepository roleEntityRepository;

    @Mock
    private RolePermissionBoundarySupport boundarySupport;

    @InjectMocks
    private UserService userService;

    @AfterEach
    void tearDown() {
        AppThreadLocal.getInstance().removeBinding();
    }

    @Test
    void queryAccount_shouldPopulateRoleCodesNamesAndDataScopeSummary() {
        AccountEntity account = new AccountEntity();
        account.setCode("acc-1");
        account.setLoginName("test");
        account.setUserName("测试用户");
        account.setPrimaryDeptCode("dept-1");
        account.setType(AccountTypeConst.NORMAL);
        account.setSuperAdmin(GlobalConst.NOT);
        AppThreadLocal.getInstance().putCurrentAccount(account);

        DeptEntity dept = new DeptEntity();
        dept.setCode("dept-1");
        dept.setName("111");
        when(deptEntityRepository.findByCodeAndDeleted("dept-1", GlobalConst.NOT)).thenReturn(Optional.of(dept));

        RoleEntity role1 = new RoleEntity();
        role1.setCode("r-1");
        role1.setName("测试");
        RoleEntity role2 = new RoleEntity();
        role2.setCode("r-2");
        role2.setName("审计员");
        when(accountRoleLinkEntityRepository.findDistinctRoleCodesByAccountCode("acc-1"))
                .thenReturn(List.of("r-1", "r-2"));
        when(roleEntityRepository.findByCodeInAndDeleted(List.of("r-1", "r-2"), GlobalConst.NOT))
                .thenReturn(List.of(role1, role2));
        when(permissionService.listAccountPermission()).thenReturn(List.of("101-04-01"));

        RolePermissionBoundarySupport.OperatorAuthority authority = new RolePermissionBoundarySupport.OperatorAuthority(
                false, true, Set.of("101-04-01"), false, false, true, false, Set.of("dept-1"));
        when(boundarySupport.resolveOperatorAuthority(account)).thenReturn(authority);
        when(boundarySupport.computeAssignableDataScopes(authority))
                .thenReturn(List.of(DataScopeEnum.CUSTOM.getCode(), DataScopeEnum.DEPT.getCode(), DataScopeEnum.SELF.getCode()));

        AccountDetailVO detail = userService.queryAccount();
        assertEquals("111", detail.getPrimaryDeptName());
        assertEquals(List.of("r-1", "r-2"), detail.getRoleCodes());
        assertEquals("测试,审计员", detail.getRoleNames());
        assertFalse(detail.getAllDataScope());
        assertEquals(List.of("dept-1"), detail.getAllowedDeptCodes());
        assertEquals(List.of(2, 3, 5), detail.getAssignableDataScopes());
    }

    @Test
    @SuppressWarnings("unchecked")
    void listUserExcludingRole_shouldExcludeBoundUsers() {
        AccountEntity current = new AccountEntity();
        current.setCode("acc-admin");
        current.setType(AccountTypeConst.ADMIN);
        current.setSuperAdmin(GlobalConst.YESI);
        AppThreadLocal.getInstance().putCurrentAccount(current);

        when(dataScopeResolver.resolve(current, "primaryDeptCode", "code"))
                .thenReturn(DataScopeContext.all("acc-admin", "primaryDeptCode", "code"));
        when(accountRoleLinkEntityRepository.findDistinctAccountCodesByRoleCode("r-1"))
                .thenReturn(List.of("acc-bound"));

        AccountEntity freeUser = new AccountEntity();
        freeUser.setCode("acc-free");
        freeUser.setUserName("可选用户");
        when(accountEntityRepository.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(freeUser)));

        List<CodeNameDTO> list = userService.listUserExcludingRole("r-1");
        assertEquals(1, list.size());
        assertEquals("acc-free", list.get(0).getCode());
    }
}
