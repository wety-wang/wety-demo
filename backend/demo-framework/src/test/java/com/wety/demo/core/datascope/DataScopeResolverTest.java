package com.wety.demo.core.datascope;

import com.wety.demo.common.constant.GlobalConst;
import com.wety.demo.common.datascope.DataScopeContext;
import com.wety.demo.common.entity.AccountDeptLinkEntityRepository;
import com.wety.demo.common.entity.AccountEntity;
import com.wety.demo.common.entity.AccountRoleLinkEntityRepository;
import com.wety.demo.common.entity.DeptEntity;
import com.wety.demo.common.entity.DeptEntityRepository;
import com.wety.demo.common.entity.RoleDeptLinkEntityRepository;
import com.wety.demo.common.entity.RoleEntity;
import com.wety.demo.common.entity.RoleEntityRepository;
import com.wety.demo.core.config.CacheConfiguration;
import com.wety.demo.common.constant.AccountTypeConst;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * {@link DataScopeResolver} 单元测试。
 */
@ExtendWith(MockitoExtension.class)
class DataScopeResolverTest {

    @Mock
    private AccountRoleLinkEntityRepository accountRoleLinkEntityRepository;

    @Mock
    private RoleEntityRepository roleEntityRepository;

    @Mock
    private AccountDeptLinkEntityRepository accountDeptLinkEntityRepository;

    @Mock
    private DeptEntityRepository deptEntityRepository;

    @Mock
    private RoleDeptLinkEntityRepository roleDeptLinkEntityRepository;

    @Mock
    private CacheManager cacheManager;

    @InjectMocks
    private DataScopeResolver dataScopeResolver;

    @Test
    void resolve_shouldReturnAllForSuperAdminFlag() {
        AccountEntity admin = new AccountEntity();
        admin.setCode("acc-admin");
        admin.setSuperAdmin(GlobalConst.YESI);

        DataScopeContext context = dataScopeResolver.resolve(admin, "primaryDeptCode", "code");

        assertTrue(context.isAll());
        assertEquals("acc-admin", context.getCurrentUserCode());
        verifyNoInteractions(accountRoleLinkEntityRepository, roleEntityRepository);
    }

    @Test
    void resolve_shouldReturnAllForLegacyAdminType() {
        AccountEntity legacyAdmin = new AccountEntity();
        legacyAdmin.setCode("acc-legacy-admin");
        legacyAdmin.setType(AccountTypeConst.ADMIN);
        legacyAdmin.setSuperAdmin(GlobalConst.NOT);

        DataScopeContext context = dataScopeResolver.resolve(legacyAdmin, "primaryDeptCode", "code");

        assertTrue(context.isAll());
        verifyNoInteractions(accountRoleLinkEntityRepository, roleEntityRepository);
    }

    @Test
    void resolve_shouldPreferAllWhenMultipleRolesIncludeAll() {
        AccountEntity user = buildNormalAccount("acc-1", "dept-a");
        RoleEntity roleSelf = buildRole("r-self", DataScopeEnum.SELF.getCode());
        RoleEntity roleAll = buildRole("r-all", DataScopeEnum.ALL.getCode());

        when(accountRoleLinkEntityRepository.findDistinctRoleCodesByAccountCode("acc-1"))
                .thenReturn(Arrays.asList("r-self", "r-all"));
        when(roleEntityRepository.findByCodeInAndDeleted(Arrays.asList("r-self", "r-all"), GlobalConst.NOT))
                .thenReturn(Arrays.asList(roleSelf, roleAll));

        DataScopeContext context = dataScopeResolver.resolve(user, "primaryDeptCode", "code");

        assertTrue(context.isAll());
        verifyNoInteractions(roleDeptLinkEntityRepository, accountDeptLinkEntityRepository, deptEntityRepository);
    }

    @Test
    void resolve_shouldUnionCustomAndDeptRolesAndFilterDisabledCustomDepts() {
        AccountEntity user = buildNormalAccount("acc-2", "dept-own");
        RoleEntity roleCustom = buildRole("r-custom", DataScopeEnum.CUSTOM.getCode());
        RoleEntity roleDept = buildRole("r-dept", DataScopeEnum.DEPT.getCode());

        when(accountRoleLinkEntityRepository.findDistinctRoleCodesByAccountCode("acc-2"))
                .thenReturn(Arrays.asList("r-custom", "r-dept"));
        when(roleEntityRepository.findByCodeInAndDeleted(Arrays.asList("r-custom", "r-dept"), GlobalConst.NOT))
                .thenReturn(Arrays.asList(roleCustom, roleDept));
        when(roleDeptLinkEntityRepository.findDistinctDeptCodesByRoleCodeInAndDeleted(
                Collections.singletonList("r-custom"), GlobalConst.NOT))
                .thenReturn(Arrays.asList("dept-x", "dept-y", "dept-disabled-or-deleted"));
        when(accountDeptLinkEntityRepository.findDistinctDeptCodesByAccountCodeAndDeleted("acc-2", GlobalConst.NOT))
                .thenReturn(Collections.singletonList("dept-own"));
        when(deptEntityRepository.findAllByStatusAndDeleted(GlobalConst.DATA_STATUS_ENABLE, GlobalConst.NOT))
                .thenReturn(Arrays.asList(
                        buildDept("dept-x", "0"),
                        buildDept("dept-y", "0"),
                        buildDept("dept-own", "0")
                ));

        DataScopeContext context = dataScopeResolver.resolve(user, "deptCode", "accountCode");

        assertFalse(context.isAll());
        assertFalse(context.isIncludeSelf());
        assertEquals(new HashSet<>(Arrays.asList("dept-x", "dept-y", "dept-own")), context.getAllowedDeptCodes());
    }

    @Test
    void resolve_shouldExpandDescendantsInMemoryWithoutAncestorsQuery() {
        AccountEntity user = buildNormalAccount("acc-3", "dept-p");
        RoleEntity roleDeptAndChild = buildRole("r-tree", DataScopeEnum.DEPT_AND_CHILD.getCode());

        DeptEntity root = buildDept("dept-p", "0");
        DeptEntity child1 = buildDept("dept-c1", "dept-p");
        DeptEntity child2 = buildDept("dept-c2", "dept-p");
        DeptEntity grandChild1 = buildDept("dept-gc1", "dept-c1");

        when(accountRoleLinkEntityRepository.findDistinctRoleCodesByAccountCode("acc-3"))
                .thenReturn(Collections.singletonList("r-tree"));
        when(roleEntityRepository.findByCodeInAndDeleted(Collections.singletonList("r-tree"), GlobalConst.NOT))
                .thenReturn(Collections.singletonList(roleDeptAndChild));
        when(accountDeptLinkEntityRepository.findDistinctDeptCodesByAccountCodeAndDeleted("acc-3", GlobalConst.NOT))
                .thenReturn(Collections.emptyList());
        when(deptEntityRepository.findAllByStatusAndDeleted(GlobalConst.DATA_STATUS_ENABLE, GlobalConst.NOT))
                .thenReturn(Arrays.asList(root, child1, child2, grandChild1));

        DataScopeContext context = dataScopeResolver.resolve(user, "primaryDeptCode", "code");

        assertFalse(context.isAll());
        assertEquals(new HashSet<>(Arrays.asList("dept-p", "dept-c1", "dept-c2", "dept-gc1")),
                context.getAllowedDeptCodes());
        verify(deptEntityRepository, times(1))
                .findAllByStatusAndDeleted(GlobalConst.DATA_STATUS_ENABLE, GlobalConst.NOT);
        verify(deptEntityRepository, never()).findAllByAncestorsContainingAndDeleted(anyString(), any());
    }

    @Test
    void resolve_shouldReuseDeptTreeCacheWhenAvailable() {
        AccountEntity user = buildNormalAccount("acc-cache", "dept-p");
        RoleEntity roleDeptAndChild = buildRole("r-tree", DataScopeEnum.DEPT_AND_CHILD.getCode());

        Cache cache = mock(Cache.class);
        List<DeptEntity> cachedDepts = Arrays.asList(
                buildDept("dept-p", "0"),
                buildDept("dept-c1", "dept-p")
        );
        when(cacheManager.getCache(CacheConfiguration.CACHE_DEPT_TREE)).thenReturn(cache);
        when(cache.get("activeDepts", List.class)).thenReturn(cachedDepts);
        when(accountRoleLinkEntityRepository.findDistinctRoleCodesByAccountCode("acc-cache"))
                .thenReturn(Collections.singletonList("r-tree"));
        when(roleEntityRepository.findByCodeInAndDeleted(Collections.singletonList("r-tree"), GlobalConst.NOT))
                .thenReturn(Collections.singletonList(roleDeptAndChild));
        when(accountDeptLinkEntityRepository.findDistinctDeptCodesByAccountCodeAndDeleted("acc-cache", GlobalConst.NOT))
                .thenReturn(Collections.emptyList());

        DataScopeContext context = dataScopeResolver.resolve(user, "primaryDeptCode", "code");

        assertEquals(new HashSet<>(Arrays.asList("dept-p", "dept-c1")), context.getAllowedDeptCodes());
        verify(deptEntityRepository, never()).findAllByStatusAndDeleted(any(), any());
    }

    @Test
    void resolve_shouldFallbackToSelfWhenNoRoleBound() {
        AccountEntity user = buildNormalAccount("acc-4", "dept-a");
        when(accountRoleLinkEntityRepository.findDistinctRoleCodesByAccountCode("acc-4"))
                .thenReturn(Collections.emptyList());

        DataScopeContext context = dataScopeResolver.resolve(user, "primaryDeptCode", "code");

        assertFalse(context.isAll());
        assertTrue(context.isIncludeSelf());
        assertTrue(context.getAllowedDeptCodes().isEmpty());
        assertEquals("acc-4", context.getCurrentUserCode());
    }

    @Test
    void resolve_shouldReturnEmptyContextWhenAccountNull() {
        DataScopeContext context = dataScopeResolver.resolve(null, "primaryDeptCode", "code");

        assertFalse(context.isAll());
        assertFalse(context.isIncludeSelf());
        assertTrue(context.getAllowedDeptCodes().isEmpty());
    }

    private AccountEntity buildNormalAccount(String code, String primaryDeptCode) {
        AccountEntity account = new AccountEntity();
        account.setCode(code);
        account.setType(AccountTypeConst.NORMAL);
        account.setSuperAdmin(GlobalConst.NOT);
        account.setPrimaryDeptCode(primaryDeptCode);
        return account;
    }

    private RoleEntity buildRole(String code, int dataScope) {
        RoleEntity role = new RoleEntity();
        role.setCode(code);
        role.setDataScope(dataScope);
        role.setDeleted(GlobalConst.NOT);
        return role;
    }

    private DeptEntity buildDept(String code, String parentCode) {
        DeptEntity dept = new DeptEntity();
        dept.setCode(code);
        dept.setParentCode(parentCode);
        dept.setStatus(GlobalConst.DATA_STATUS_ENABLE);
        dept.setDeleted(GlobalConst.NOT);
        return dept;
    }
}
