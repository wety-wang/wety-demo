package com.wety.demo.module.user.support;

import com.wety.demo.common.constant.GlobalConst;
import com.wety.demo.common.entity.AccountEntity;
import com.wety.demo.common.entity.AccountRoleLinkEntityRepository;
import com.wety.demo.common.entity.RoleDeptLinkEntityRepository;
import com.wety.demo.common.entity.RoleEntity;
import com.wety.demo.common.entity.RoleEntityRepository;
import com.wety.demo.common.entity.RolePermissionLinkEntityRepository;
import com.wety.demo.common.exception.CustomException;
import com.wety.demo.core.annotation.PermissionHolder;
import com.wety.demo.core.datascope.DataScopeContext;
import com.wety.demo.core.datascope.DataScopeEnum;
import com.wety.demo.core.datascope.DataScopeResolver;
import com.wety.demo.module.user.constant.AccountTypeConst;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

/**
 * {@link RolePermissionBoundarySupport} 单元测试。
 */
@ExtendWith(MockitoExtension.class)
class RolePermissionBoundarySupportTest {

    @Mock
    private AccountRoleLinkEntityRepository accountRoleLinkEntityRepository;

    @Mock
    private RoleEntityRepository roleEntityRepository;

    @Mock
    private RolePermissionLinkEntityRepository rolePermissionLinkEntityRepository;

    @Mock
    private RoleDeptLinkEntityRepository roleDeptLinkEntityRepository;

    @Mock
    private DataScopeResolver dataScopeResolver;

    @InjectMocks
    private RolePermissionBoundarySupport boundarySupport;

    @Test
    void assertRoleManageable_shouldRejectHigherPermissionOrScopeRole() {
        AccountEntity operator = buildNormalAccount("acc-op");
        RoleEntity opRole = buildRole("r-op", "部门管理员", DataScopeEnum.DEPT.getCode());
        mockOperatorAuthority(operator, opRole, List.of("101-04-00", "101-04-01"), Set.of("dept-1"));

        RoleEntity higherPermRole = buildRole("r-perm", "用户管理员", DataScopeEnum.DEPT.getCode());
        when(rolePermissionLinkEntityRepository.findPermissionCodesByRoleCode("r-perm"))
                .thenReturn(List.of("101-03-02"));
        assertThrows(CustomException.class,
                () -> boundarySupport.assertRoleManageable(operator, higherPermRole));

        RoleEntity higherScopeRole = buildRole("r-scope", "全局角色", DataScopeEnum.ALL.getCode());
        when(rolePermissionLinkEntityRepository.findPermissionCodesByRoleCode("r-scope"))
                .thenReturn(List.of("101-04-01"));
        assertThrows(CustomException.class,
                () -> boundarySupport.assertRoleManageable(operator, higherScopeRole));

        RoleEntity otherDeptRole = buildRole("r-other-dept", "跨部门自定义角色", DataScopeEnum.CUSTOM.getCode());
        when(rolePermissionLinkEntityRepository.findPermissionCodesByRoleCode("r-other-dept"))
                .thenReturn(List.of("101-04-01"));
        when(roleDeptLinkEntityRepository.findDistinctDeptCodesByRoleCodeAndDeleted("r-other-dept", GlobalConst.NOT))
                .thenReturn(List.of("dept-2"));
        assertThrows(CustomException.class,
                () -> boundarySupport.assertRoleManageable(operator, otherDeptRole));
    }

    @Test
    void filterManageableRolesAndComputeScopes_shouldRespectOperatorBoundary() {
        AccountEntity operator = buildNormalAccount("acc-op");
        RoleEntity opRole = buildRole("r-op", "部门管理员", DataScopeEnum.DEPT.getCode());
        mockOperatorAuthority(operator, opRole, List.of("101-04-00", "101-04-01"), Set.of("dept-1"));

        RoleEntity selfRole = buildRole("r-self", "仅本人角色", DataScopeEnum.SELF.getCode());
        RoleEntity allRole = buildRole("r-all", "全量角色", DataScopeEnum.ALL.getCode());
        when(rolePermissionLinkEntityRepository.findPermissionCodesByRoleCode("r-self"))
                .thenReturn(List.of("101-04-01"));
        when(rolePermissionLinkEntityRepository.findPermissionCodesByRoleCode("r-all"))
                .thenReturn(List.of("101-04-01"));

        List<RoleEntity> filtered = boundarySupport.filterManageableRoles(operator, List.of(selfRole, allRole));
        assertEquals(1, filtered.size());
        assertEquals("r-self", filtered.get(0).getCode());

        RolePermissionBoundarySupport.OperatorAuthority authority = boundarySupport.resolveOperatorAuthority(operator);
        List<Integer> assignableScopes = boundarySupport.computeAssignableDataScopes(authority);
        assertTrue(assignableScopes.contains(DataScopeEnum.CUSTOM.getCode()));
        assertTrue(assignableScopes.contains(DataScopeEnum.DEPT.getCode()));
        assertTrue(assignableScopes.contains(DataScopeEnum.SELF.getCode()));
        assertFalse(assignableScopes.contains(DataScopeEnum.ALL.getCode()));
        assertFalse(assignableScopes.contains(DataScopeEnum.DEPT_AND_CHILD.getCode()));
    }

    @Test
    void filterPermissionTree_shouldOnlyKeepOperatorOwnedBranches() {
        AccountEntity operator = buildNormalAccount("acc-op");
        RoleEntity opRole = buildRole("r-op", "部分权限角色", DataScopeEnum.SELF.getCode());
        when(accountRoleLinkEntityRepository.findDistinctRoleCodesByAccountCode("acc-op"))
                .thenReturn(List.of("r-op"));
        when(roleEntityRepository.findByCodeInAndDeleted(List.of("r-op"), GlobalConst.NOT))
                .thenReturn(List.of(opRole));
        when(rolePermissionLinkEntityRepository.findPermissionCodesByRoleCodeIn(List.of("r-op")))
                .thenReturn(List.of("101-00-00", "101-04-00", "101-04-01"));
        when(dataScopeResolver.resolve(operator, "primaryDeptCode", "code"))
                .thenReturn(DataScopeContext.empty("acc-op", "primaryDeptCode", "code"));

        PermissionHolder leafAllowed = node("101-04-01", "查看列表");
        PermissionHolder leafDenied = node("101-04-02", "新增角色");
        PermissionHolder roleGroup = node("101-04-00", "角色管理");
        roleGroup.setChildren(List.of(leafAllowed, leafDenied));
        PermissionHolder orgRoot = node("101-00-00", "组织架构");
        orgRoot.setChildren(List.of(roleGroup));
        PermissionHolder sysRoot = node("103-00-00", "系统管理");

        List<PermissionHolder> filtered = boundarySupport.filterPermissionTree(operator, List.of(orgRoot, sysRoot));
        assertEquals(1, filtered.size());
        assertEquals("101-00-00", filtered.get(0).getCode());
        assertEquals(1, filtered.get(0).getChildren().get(0).getChildren().size());
        assertEquals("101-04-01", filtered.get(0).getChildren().get(0).getChildren().get(0).getCode());

        assertEquals(List.of("101-04-01"),
                boundarySupport.filterLeafCodes(operator, List.of("101-04-01", "101-04-02")));
    }

    private void mockOperatorAuthority(AccountEntity operator,
                                       RoleEntity opRole,
                                       List<String> perms,
                                       Set<String> allowedDepts) {
        when(accountRoleLinkEntityRepository.findDistinctRoleCodesByAccountCode(operator.getCode()))
                .thenReturn(List.of(opRole.getCode()));
        when(roleEntityRepository.findByCodeInAndDeleted(List.of(opRole.getCode()), GlobalConst.NOT))
                .thenReturn(List.of(opRole));
        when(rolePermissionLinkEntityRepository.findPermissionCodesByRoleCodeIn(List.of(opRole.getCode())))
                .thenReturn(perms);
        DataScopeContext ctx = new DataScopeContext();
        ctx.setAll(false);
        ctx.setAllowedDeptCodes(allowedDepts);
        ctx.setIncludeSelf(true);
        ctx.setCurrentUserCode(operator.getCode());
        when(dataScopeResolver.resolve(operator, "primaryDeptCode", "code")).thenReturn(ctx);
    }

    private PermissionHolder node(String code, String name) {
        PermissionHolder holder = new PermissionHolder();
        holder.setCode(code);
        holder.setName(name);
        return holder;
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
