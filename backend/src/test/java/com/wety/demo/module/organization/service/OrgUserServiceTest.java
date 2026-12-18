package com.wety.demo.module.organization.service;

import com.wety.demo.common.constant.GlobalConst;
import com.wety.demo.common.entity.AccountDeptLinkEntity;
import com.wety.demo.common.entity.AccountDeptLinkEntityRepository;
import com.wety.demo.common.entity.AccountEntity;
import com.wety.demo.common.entity.AccountEntityRepository;
import com.wety.demo.common.entity.AccountPositionLinkEntityRepository;
import com.wety.demo.common.entity.AccountRoleLinkEntity;
import com.wety.demo.common.entity.AccountRoleLinkEntityRepository;
import com.wety.demo.common.entity.AccountSessionEntityRepository;
import com.wety.demo.common.entity.DeptEntity;
import com.wety.demo.common.entity.DeptEntityRepository;
import com.wety.demo.common.entity.PositionEntityRepository;
import com.wety.demo.common.entity.RoleEntity;
import com.wety.demo.common.entity.RoleEntityRepository;
import com.wety.demo.common.entity.RolePermissionLinkEntityRepository;
import com.wety.demo.common.entity.RoleDeptLinkEntityRepository;
import com.wety.demo.common.exception.CustomException;
import com.wety.demo.common.util.SM2Utils;
import com.wety.demo.core.datascope.DataScopeChecker;
import com.wety.demo.core.datascope.DataScopeEnum;
import com.wety.demo.core.datascope.DataScopeResolver;
import com.wety.demo.core.misc.AppThreadLocal;
import com.wety.demo.common.excel.ExcelImportResultVO;
import com.wety.demo.module.organization.dto.OrgUserAddDTO;
import com.wety.demo.module.organization.dto.OrgUserImportExcelVO;
import com.wety.demo.module.organization.dto.OrgUserResetPasswordDTO;
import com.wety.demo.module.organization.dto.OrgUserStatusUpdateDTO;
import com.wety.demo.module.organization.dto.OrgUserUpdateDTO;
import com.wety.demo.module.system.service.SysConfigService;
import com.wety.demo.module.user.constant.AccountTypeConst;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@link OrgUserService} 单元测试。
 */
@ExtendWith(MockitoExtension.class)
class OrgUserServiceTest {

    @Mock
    private AccountEntityRepository accountEntityRepository;

    @Mock
    private DeptEntityRepository deptEntityRepository;

    @Mock
    private PositionEntityRepository positionEntityRepository;

    @Mock
    private RoleEntityRepository roleEntityRepository;

    @Mock
    private AccountDeptLinkEntityRepository accountDeptLinkEntityRepository;

    @Mock
    private AccountPositionLinkEntityRepository accountPositionLinkEntityRepository;

    @Mock
    private AccountRoleLinkEntityRepository accountRoleLinkEntityRepository;

    @Mock
    private RolePermissionLinkEntityRepository rolePermissionLinkEntityRepository;

    @Mock
    private RoleDeptLinkEntityRepository roleDeptLinkEntityRepository;

    @Mock
    private AccountSessionEntityRepository accountSessionEntityRepository;

    @Mock
    private DataScopeChecker dataScopeChecker;

    @Mock
    private DataScopeResolver dataScopeResolver;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Spy
    @InjectMocks
    private OrgUserService orgUserService;

    @AfterEach
    void tearDown() {
        AppThreadLocal.getInstance().removeBinding();
    }

    @Test
    void add_shouldForceNormalNonSuperAdminAccount() {
        AccountEntity operator = buildAccount("acc-mgr", "dept-a", GlobalConst.NOT, AccountTypeConst.NORMAL);
        AppThreadLocal.getInstance().putCurrentAccount(operator);

        DeptEntity dept = new DeptEntity();
        dept.setCode("dept-a");
        when(accountEntityRepository.existsByLoginNameAndDeleted("alice", GlobalConst.NOT)).thenReturn(false);
        when(deptEntityRepository.findByCodeAndDeleted("dept-a", GlobalConst.NOT)).thenReturn(Optional.of(dept));
        doReturn("$2a$10$mockedBcryptHash").when(orgUserService).encodeDecryptedPassword("cipher-pass");

        OrgUserAddDTO dto = new OrgUserAddDTO();
        dto.setLoginName("alice");
        dto.setUserName("Alice");
        dto.setPassword("cipher-pass");
        dto.setPrimaryDeptCode("dept-a");

        orgUserService.add(dto);

        ArgumentCaptor<AccountEntity> captor = ArgumentCaptor.forClass(AccountEntity.class);
        verify(accountEntityRepository).save(captor.capture());
        AccountEntity saved = captor.getValue();
        assertEquals(GlobalConst.NOT, saved.getSuperAdmin());
        assertEquals(GlobalConst.NOT, saved.getDeleted());
        assertEquals(AccountTypeConst.NORMAL, saved.getType());
        assertEquals("dept-a", saved.getPrimaryDeptCode());
        assertEquals("acc-mgr", saved.getCreateUser());
        verify(dataScopeChecker).assertAccessible("dept-a", null);
    }

    @Test
    void delete_shouldRejectBuiltInSuperAdmin() {
        AccountEntity operator = buildAccount("acc-admin-2", "dept-root", GlobalConst.YESI, AccountTypeConst.ADMIN);
        AppThreadLocal.getInstance().putCurrentAccount(operator);

        AccountEntity superAdmin = buildAccount("acc-admin", "dept-root", GlobalConst.YESI, AccountTypeConst.ADMIN);
        when(accountEntityRepository.findByCodeAndDeleted("acc-admin", GlobalConst.NOT))
                .thenReturn(Optional.of(superAdmin));

        CustomException ex = assertThrows(CustomException.class, () -> orgUserService.delete("acc-admin"));
        assertTrue(ex.getMessage().contains("超级管理员"));
    }

    @Test
    void updateStatus_shouldRejectDisablingBuiltInSuperAdmin() {
        AccountEntity operator = buildAccount("acc-admin-2", "dept-root", GlobalConst.YESI, AccountTypeConst.ADMIN);
        AppThreadLocal.getInstance().putCurrentAccount(operator);

        AccountEntity superAdmin = buildAccount("acc-admin", "dept-root", GlobalConst.YESI, AccountTypeConst.ADMIN);
        when(accountEntityRepository.findByCodeAndDeleted("acc-admin", GlobalConst.NOT))
                .thenReturn(Optional.of(superAdmin));

        OrgUserStatusUpdateDTO dto = new OrgUserStatusUpdateDTO();
        dto.setCode("acc-admin");
        dto.setDisabled(GlobalConst.YESI);

        CustomException ex = assertThrows(CustomException.class, () -> orgUserService.updateStatus(dto));
        assertTrue(ex.getMessage().contains("超级管理员"));
    }

    @Test
    void update_shouldRejectNonSuperAdminModifyingSuperAdmin() {
        AccountEntity normalOp = buildAccount("acc-mgr", "dept-root", GlobalConst.NOT, AccountTypeConst.NORMAL);
        AppThreadLocal.getInstance().putCurrentAccount(normalOp);

        AccountEntity superAdmin = buildAccount("acc-admin", "dept-root", GlobalConst.YESI, AccountTypeConst.ADMIN);
        when(accountEntityRepository.findByCodeAndDeleted("acc-admin", GlobalConst.NOT))
                .thenReturn(Optional.of(superAdmin));

        OrgUserUpdateDTO dto = new OrgUserUpdateDTO();
        dto.setCode("acc-admin");
        dto.setUserName("Hacked");
        dto.setPrimaryDeptCode("dept-root");

        CustomException ex = assertThrows(CustomException.class, () -> orgUserService.update(dto));
        assertTrue(ex.getMessage().contains("超级管理员"));
    }

    @Test
    void resetPassword_shouldRejectNonSuperAdminResettingSuperAdminPassword() {
        AccountEntity normalOp = buildAccount("acc-mgr", "dept-root", GlobalConst.NOT, AccountTypeConst.NORMAL);
        AppThreadLocal.getInstance().putCurrentAccount(normalOp);

        AccountEntity superAdmin = buildAccount("acc-admin", "dept-root", GlobalConst.YESI, AccountTypeConst.ADMIN);
        when(accountEntityRepository.findByCodeAndDeleted("acc-admin", GlobalConst.NOT))
                .thenReturn(Optional.of(superAdmin));

        OrgUserResetPasswordDTO dto = new OrgUserResetPasswordDTO();
        dto.setCode("acc-admin");
        dto.setNewPassword("cipher-new-pass");

        CustomException ex = assertThrows(CustomException.class, () -> orgUserService.resetPassword(dto));
        assertTrue(ex.getMessage().contains("超级管理员"));
    }

    @Test
    void delete_shouldRejectDeletingCurrentLoginAccount() {
        AccountEntity self = buildAccount("acc-self", "dept-a", GlobalConst.NOT, AccountTypeConst.NORMAL);
        AppThreadLocal.getInstance().putCurrentAccount(self);

        when(accountEntityRepository.findByCodeAndDeleted("acc-self", GlobalConst.NOT))
                .thenReturn(Optional.of(self));

        CustomException ex = assertThrows(CustomException.class, () -> orgUserService.delete("acc-self"));
        assertTrue(ex.getMessage().contains("当前登录账号"));
    }

    @Test
    void updateStatus_shouldRejectDisablingCurrentLoginAccount() {
        AccountEntity self = buildAccount("acc-self", "dept-a", GlobalConst.NOT, AccountTypeConst.NORMAL);
        AppThreadLocal.getInstance().putCurrentAccount(self);

        when(accountEntityRepository.findByCodeAndDeleted("acc-self", GlobalConst.NOT))
                .thenReturn(Optional.of(self));

        OrgUserStatusUpdateDTO dto = new OrgUserStatusUpdateDTO();
        dto.setCode("acc-self");
        dto.setDisabled(GlobalConst.YESI);

        CustomException ex = assertThrows(CustomException.class, () -> orgUserService.updateStatus(dto));
        assertTrue(ex.getMessage().contains("当前登录账号"));
    }

    @Test
    void query_shouldBlockHorizontalPrivilegeEscalationViaDataScopeChecker() {
        AccountEntity target = buildAccount("acc-other", "dept-b", GlobalConst.NOT, AccountTypeConst.NORMAL);
        when(accountEntityRepository.findByCodeAndDeleted("acc-other", GlobalConst.NOT))
                .thenReturn(Optional.of(target));
        doThrow(new CustomException("无权操作该数据，超出当前账号数据权限范围", 402))
                .when(dataScopeChecker).assertAccessible("dept-b", "acc-other");

        CustomException ex = assertThrows(CustomException.class, () -> orgUserService.query("acc-other"));
        assertEquals(402, ex.getCode());
    }

    @Test
    void add_shouldFlushBeforeSavingRolesForSuperAdmin() {
        AccountEntity admin = buildAccount("acc-admin", "dept-root", GlobalConst.YESI, AccountTypeConst.ADMIN);
        AppThreadLocal.getInstance().putCurrentAccount(admin);

        DeptEntity dept = new DeptEntity();
        dept.setCode("dept-a");
        RoleEntity role = buildRole("r-1", "普通角色", DataScopeEnum.SELF.getCode());
        when(accountEntityRepository.existsByLoginNameAndDeleted("bob", GlobalConst.NOT)).thenReturn(false);
        when(deptEntityRepository.findByCodeAndDeleted("dept-a", GlobalConst.NOT)).thenReturn(Optional.of(dept));
        when(roleEntityRepository.findByCodeInAndDeleted(Set.of("r-1"), GlobalConst.NOT))
                .thenReturn(Collections.singletonList(role));
        doReturn("$2a$10$hash").when(orgUserService).encodeDecryptedPassword("cipher-pass");

        OrgUserAddDTO dto = new OrgUserAddDTO();
        dto.setLoginName("bob");
        dto.setUserName("Bob");
        dto.setPassword("cipher-pass");
        dto.setPrimaryDeptCode("dept-a");
        dto.setRoleCodes(Collections.singletonList("r-1"));

        orgUserService.add(dto);

        InOrder inOrder = inOrder(accountRoleLinkEntityRepository);
        inOrder.verify(accountRoleLinkEntityRepository).deleteByAccountCode(any());
        inOrder.verify(accountRoleLinkEntityRepository).flush();
        inOrder.verify(accountRoleLinkEntityRepository).saveAll(any());
    }

    @Test
    void add_shouldRejectRolePrivilegeEscalationForNonSuperAdmin() {
        AccountEntity operator = buildAccount("acc-mgr", "dept-a", GlobalConst.NOT, AccountTypeConst.NORMAL);
        AppThreadLocal.getInstance().putCurrentAccount(operator);

        DeptEntity dept = new DeptEntity();
        dept.setCode("dept-a");
        when(accountEntityRepository.existsByLoginNameAndDeleted("charlie", GlobalConst.NOT)).thenReturn(false);
        when(deptEntityRepository.findByCodeAndDeleted("dept-a", GlobalConst.NOT)).thenReturn(Optional.of(dept));

        RoleEntity opRole = buildRole("r-mgr", "部门主管", DataScopeEnum.DEPT.getCode());
        RoleEntity highRole = buildRole("r-high", "系统管理员角色", DataScopeEnum.ALL.getCode());
        when(roleEntityRepository.findByCodeInAndDeleted(Set.of("r-high"), GlobalConst.NOT))
                .thenReturn(Collections.singletonList(highRole));
        when(accountRoleLinkEntityRepository.findDistinctRoleCodesByAccountCode("acc-mgr"))
                .thenReturn(Collections.singletonList("r-mgr"));
        when(roleEntityRepository.findByCodeInAndDeleted(Collections.singletonList("r-mgr"), GlobalConst.NOT))
                .thenReturn(Collections.singletonList(opRole));
        when(rolePermissionLinkEntityRepository.findPermissionCodesByRoleCodeIn(Collections.singletonList("r-mgr")))
                .thenReturn(Collections.singletonList("101-03-01"));
        when(rolePermissionLinkEntityRepository.findPermissionCodesByRoleCode("r-high"))
                .thenReturn(Arrays.asList("101-03-01", "101-04-06"));

        OrgUserAddDTO dto = new OrgUserAddDTO();
        dto.setLoginName("charlie");
        dto.setUserName("Charlie");
        dto.setPassword("cipher-pass");
        dto.setPrimaryDeptCode("dept-a");
        dto.setRoleCodes(Collections.singletonList("r-high"));

        CustomException ex = assertThrows(CustomException.class, () -> orgUserService.add(dto));
        assertTrue(ex.getMessage().contains("无权分配"));
        verify(accountEntityRepository, never()).save(any());
    }

    @Test
    void update_shouldAllowSafeSelfRoleUpdateRejectEscalationAndPreserveSecondaryDeptsOnPromote() {
        AccountEntity self = buildAccount("acc-self", "dept-a", GlobalConst.NOT, AccountTypeConst.NORMAL);
        AppThreadLocal.getInstance().putCurrentAccount(self);

        DeptEntity deptB = new DeptEntity();
        deptB.setCode("dept-b");
        when(accountEntityRepository.findByCodeAndDeleted("acc-self", GlobalConst.NOT)).thenReturn(Optional.of(self));
        when(deptEntityRepository.findByCodeAndDeleted("dept-b", GlobalConst.NOT)).thenReturn(Optional.of(deptB));

        RoleEntity selfRole = buildRole("r-normal", "普通角色", DataScopeEnum.DEPT.getCode());
        RoleEntity adminRole = buildRole("r-admin", "系统角色", DataScopeEnum.ALL.getCode());
        when(accountRoleLinkEntityRepository.findDistinctRoleCodesByAccountCode("acc-self"))
                .thenReturn(Collections.singletonList("r-normal"));
        when(roleEntityRepository.findByCodeInAndDeleted(Collections.singletonList("r-normal"), GlobalConst.NOT))
                .thenReturn(Collections.singletonList(selfRole));
        when(rolePermissionLinkEntityRepository.findPermissionCodesByRoleCodeIn(Collections.singletonList("r-normal")))
                .thenReturn(Collections.singletonList("101-03-03"));
        when(roleEntityRepository.findByCodeInAndDeleted(Set.of("r-normal", "r-admin"), GlobalConst.NOT))
                .thenReturn(Arrays.asList(selfRole, adminRole));
        when(rolePermissionLinkEntityRepository.findPermissionCodesByRoleCode("r-normal"))
                .thenReturn(Collections.singletonList("101-03-03"));
        when(rolePermissionLinkEntityRepository.findPermissionCodesByRoleCode("r-admin"))
                .thenReturn(Arrays.asList("101-03-03", "101-04-06"));

        // 给自己分配超出自身权限的高权角色时仍应被拦截
        OrgUserUpdateDTO escalationDto = new OrgUserUpdateDTO();
        escalationDto.setCode("acc-self");
        escalationDto.setUserName("Self");
        escalationDto.setPrimaryDeptCode("dept-b");
        escalationDto.setRoleCodes(Arrays.asList("r-normal", "r-admin"));

        CustomException ex = assertThrows(CustomException.class, () -> orgUserService.update(escalationDto));
        assertTrue(ex.getMessage().contains("无权分配"));

        // 给自己分配合法角色并切换主部门到兼职部门 dept-b：应放行且保留 leaderFlag 并仅删除旧主部门
        when(roleEntityRepository.findByCodeInAndDeleted(Set.of("r-normal"), GlobalConst.NOT))
                .thenReturn(Collections.singletonList(selfRole));

        AccountDeptLinkEntity oldPrimary = new AccountDeptLinkEntity();
        oldPrimary.setAccountCode("acc-self");
        oldPrimary.setDeptCode("dept-a");
        oldPrimary.setPrimaryFlag(GlobalConst.YESI);
        oldPrimary.setLeaderFlag(GlobalConst.NOT);

        AccountDeptLinkEntity secondary = new AccountDeptLinkEntity();
        secondary.setAccountCode("acc-self");
        secondary.setDeptCode("dept-b");
        secondary.setPrimaryFlag(GlobalConst.NOT);
        secondary.setLeaderFlag(GlobalConst.YESI);

        AccountDeptLinkEntity otherSecondary = new AccountDeptLinkEntity();
        otherSecondary.setAccountCode("acc-self");
        otherSecondary.setDeptCode("dept-c");
        otherSecondary.setPrimaryFlag(GlobalConst.NOT);
        otherSecondary.setLeaderFlag(GlobalConst.NOT);

        when(accountDeptLinkEntityRepository.findAllByAccountCodeAndDeleted("acc-self", GlobalConst.NOT))
                .thenReturn(Arrays.asList(oldPrimary, secondary, otherSecondary));

        OrgUserUpdateDTO safeDto = new OrgUserUpdateDTO();
        safeDto.setCode("acc-self");
        safeDto.setUserName("SelfUpdated");
        safeDto.setPrimaryDeptCode("dept-b");
        safeDto.setRoleCodes(Collections.singletonList("r-normal"));

        orgUserService.update(safeDto);

        assertEquals(GlobalConst.YESI, secondary.getPrimaryFlag());
        assertEquals(GlobalConst.YESI, secondary.getLeaderFlag());
        verify(accountDeptLinkEntityRepository).deleteAll(Collections.singletonList(oldPrimary));
        verify(accountDeptLinkEntityRepository).save(secondary);
        verify(accountRoleLinkEntityRepository).deleteByAccountCode("acc-self");
        verify(accountRoleLinkEntityRepository).saveAll(any());
    }

    @Test
    void encodeDecryptedPassword_shouldEnforceConfiguredMinLengthAndFallbackTo6() {
        // 未注入 SysConfigService 时兜底 6 位
        when(passwordEncoder.encode("Pass12")).thenReturn("encoded-6");
        assertEquals("encoded-6", orgUserService.encodeDecryptedPassword(SM2Utils.encrypt("Pass12")));
        assertThrows(CustomException.class,
                () -> orgUserService.encodeDecryptedPassword(SM2Utils.encrypt("12345")));

        // 注入 SysConfigService 配置最小长度为 10
        SysConfigService mockConfigService = mock(SysConfigService.class);
        when(mockConfigService.getIntValue(SysConfigService.KEY_PASSWORD_MIN_LENGTH, 6, 6, 32))
                .thenReturn(10);
        ReflectionTestUtils.setField(orgUserService, "sysConfigService", mockConfigService);

        CustomException ex = assertThrows(CustomException.class,
                () -> orgUserService.encodeDecryptedPassword(SM2Utils.encrypt("Pass1234")));
        assertTrue(ex.getMessage().contains("10"));

        when(passwordEncoder.encode("Pass123456")).thenReturn("encoded-10");
        assertEquals("encoded-10", orgUserService.encodeDecryptedPassword(SM2Utils.encrypt("Pass123456")));
    }

    @Test
    @SuppressWarnings("deprecation")
    void add_shouldCheckActiveLoginNameOnlyAndRejectActiveDuplicate() {
        AccountEntity operator = buildAccount("acc-mgr", "dept-a", GlobalConst.NOT, AccountTypeConst.NORMAL);
        AppThreadLocal.getInstance().putCurrentAccount(operator);

        when(accountEntityRepository.existsByLoginNameAndDeleted("alice", GlobalConst.NOT)).thenReturn(true);

        OrgUserAddDTO dto = new OrgUserAddDTO();
        dto.setLoginName("alice");
        dto.setUserName("Alice");
        dto.setPassword("cipher-pass");
        dto.setPrimaryDeptCode("dept-a");

        CustomException ex = assertThrows(CustomException.class, () -> orgUserService.add(dto));
        assertTrue(ex.getMessage().contains("已存在"));
        verify(accountEntityRepository, never()).existsByLoginName("alice");
        verify(accountEntityRepository, never()).save(any());
    }

    @Test
    @SuppressWarnings("deprecation")
    void importUsers_shouldAllowReusingDeletedLoginNameAndRejectActiveDuplicate() {
        AccountEntity admin = buildAccount("acc-admin", "dept-root", GlobalConst.YESI, AccountTypeConst.ADMIN);
        AppThreadLocal.getInstance().putCurrentAccount(admin);

        DeptEntity dept = new DeptEntity();
        dept.setCode("dept-a");
        when(accountEntityRepository.existsByLoginNameAndDeleted("reusedUser", GlobalConst.NOT)).thenReturn(false);
        when(accountEntityRepository.existsByLoginNameAndDeleted("activeUser", GlobalConst.NOT)).thenReturn(true);
        when(deptEntityRepository.findByCodeAndDeleted("dept-a", GlobalConst.NOT)).thenReturn(Optional.of(dept));
        when(passwordEncoder.encode("Pass123456")).thenReturn("$2a$10$encoded");

        OrgUserImportExcelVO reusableRow = new OrgUserImportExcelVO();
        reusableRow.setLoginName("reusedUser");
        reusableRow.setUserName("Reused");
        reusableRow.setPassword("Pass123456");
        reusableRow.setPrimaryDeptCode("dept-a");

        OrgUserImportExcelVO duplicateRow = new OrgUserImportExcelVO();
        duplicateRow.setLoginName("activeUser");
        duplicateRow.setUserName("Active");
        duplicateRow.setPassword("Pass123456");
        duplicateRow.setPrimaryDeptCode("dept-a");

        ExcelImportResultVO result = orgUserService.importUsers(Arrays.asList(reusableRow, duplicateRow));

        assertEquals(2, result.getTotalCount());
        assertEquals(1, result.getSuccessCount());
        assertEquals(1, result.getFailCount());
        assertTrue(result.getErrors().get(0).getMessage().contains("activeUser"));
        verify(accountEntityRepository, never()).existsByLoginName(any());
        verify(accountEntityRepository).save(any(AccountEntity.class));
    }

    private RoleEntity buildRole(String code, String name, int dataScope) {
        RoleEntity role = new RoleEntity();
        role.setCode(code);
        role.setName(name);
        role.setDataScope(dataScope);
        role.setDeleted(GlobalConst.NOT);
        return role;
    }

    private AccountEntity buildAccount(String code, String primaryDeptCode, Integer superAdmin, String type) {
        AccountEntity account = new AccountEntity();
        account.setCode(code);
        account.setPrimaryDeptCode(primaryDeptCode);
        account.setSuperAdmin(superAdmin);
        account.setType(type);
        account.setDeleted(GlobalConst.NOT);
        account.setDisabled(GlobalConst.NOT);
        return account;
    }
}
