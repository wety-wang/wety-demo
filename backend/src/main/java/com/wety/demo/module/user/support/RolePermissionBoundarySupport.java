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
import com.wety.demo.core.misc.AppThreadLocal;
import com.wety.demo.module.user.constant.AccountTypeConst;
import jakarta.annotation.Resource;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * 角色功能权限与数据权限边界校验支撑组件。
 *
 * <p>集中校验操作人是否具备管理/分配目标角色、功能权限及数据权限范围的资格，
 * 防止非超级管理员通过角色管理或用户授权链路实现垂直提权与跨部门越权。</p>
 */
@Component
public class RolePermissionBoundarySupport {

    @Resource
    private AccountRoleLinkEntityRepository accountRoleLinkEntityRepository;

    @Resource
    private RoleEntityRepository roleEntityRepository;

    @Resource
    private RolePermissionLinkEntityRepository rolePermissionLinkEntityRepository;

    @Resource
    private RoleDeptLinkEntityRepository roleDeptLinkEntityRepository;

    @Resource
    private DataScopeResolver dataScopeResolver;

    /**
     * 判断账号是否为内置超级管理员（兼容存量 {@code type=admin} 账号）。
     *
     * @param account 账号实体
     * @return true 表示超级管理员
     */
    public boolean isSuperAdmin(AccountEntity account) {
        if (account == null) {
            return false;
        }
        return GlobalConst.YESI.equals(account.getSuperAdmin())
                || AccountTypeConst.ADMIN.equals(account.getType());
    }

    /**
     * 获取当前已登录操作人账号；未登录或状态无效时抛出 401 业务异常。
     *
     * @return 当前操作人账号实体
     */
    public AccountEntity requireOperator() {
        AccountEntity operator = AppThreadLocal.getInstance().getCurrentAccount();
        if (operator == null
                || StringUtils.isBlank(operator.getCode())
                || GlobalConst.YESI.equals(operator.getDeleted())
                || GlobalConst.DATA_STATUS_YES.equals(operator.getDisabled())) {
            throw new CustomException("未登录或无权执行该操作", 401);
        }
        return operator;
    }

    /**
     * 解析指定操作人的权限边界摘要（功能权限、数据范围上限与可见部门集合）。
     *
     * @param operator 操作人账号实体
     * @return 权限边界摘要
     */
    public OperatorAuthority resolveOperatorAuthority(AccountEntity operator) {
        if (operator == null || StringUtils.isBlank(operator.getCode())) {
            return OperatorAuthority.empty();
        }
        if (isSuperAdmin(operator)) {
            return OperatorAuthority.superAdmin();
        }

        List<String> opRoleCodes = accountRoleLinkEntityRepository
                .findDistinctRoleCodesByAccountCode(operator.getCode());
        if (CollectionUtils.isEmpty(opRoleCodes)) {
            return OperatorAuthority.empty();
        }
        List<RoleEntity> opRoles = roleEntityRepository.findByCodeInAndDeleted(opRoleCodes, GlobalConst.NOT);
        if (CollectionUtils.isEmpty(opRoles)) {
            return OperatorAuthority.empty();
        }

        List<String> validRoleCodes = new ArrayList<>(opRoles.size());
        boolean hasAllScope = false;
        boolean hasDeptAndChildScope = false;
        boolean hasDeptScope = false;
        boolean hasCustomScope = false;

        for (RoleEntity role : opRoles) {
            validRoleCodes.add(role.getCode());
            DataScopeEnum scope = DataScopeEnum.fromCode(role.getDataScope());
            if (scope == DataScopeEnum.ALL) {
                hasAllScope = true;
            } else if (scope == DataScopeEnum.DEPT_AND_CHILD) {
                hasDeptAndChildScope = true;
                hasDeptScope = true;
            } else if (scope == DataScopeEnum.DEPT) {
                hasDeptScope = true;
            } else if (scope == DataScopeEnum.CUSTOM) {
                hasCustomScope = true;
            }
        }

        List<String> opPerms = rolePermissionLinkEntityRepository.findPermissionCodesByRoleCodeIn(validRoleCodes);
        Set<String> permissionSet = CollectionUtils.isEmpty(opPerms)
                ? Collections.emptySet()
                : new HashSet<>(opPerms);

        Set<String> allowedDeptCodes = Collections.emptySet();
        if (!hasAllScope && dataScopeResolver != null) {
            DataScopeContext ctx = dataScopeResolver.resolve(operator, "primaryDeptCode", "code");
            if (ctx.isAll()) {
                hasAllScope = true;
            } else if (!CollectionUtils.isEmpty(ctx.getAllowedDeptCodes())) {
                allowedDeptCodes = new LinkedHashSet<>(ctx.getAllowedDeptCodes());
            }
        }

        return new OperatorAuthority(
                false,
                true,
                permissionSet,
                hasAllScope,
                hasDeptAndChildScope,
                hasDeptScope,
                hasCustomScope,
                allowedDeptCodes
        );
    }

    /**
     * 计算操作人允许分配的数据权限范围编码列表（用于个人中心下发给前端收敛选项）。
     *
     * @param authority 操作人权限边界摘要
     * @return 可分配的数据范围编码列表
     */
    public List<Integer> computeAssignableDataScopes(OperatorAuthority authority) {
        if (authority == null) {
            return Collections.singletonList(DataScopeEnum.SELF.getCode());
        }
        if (authority.isSuperAdmin() || authority.isHasAllScope()) {
            return List.of(
                    DataScopeEnum.ALL.getCode(),
                    DataScopeEnum.CUSTOM.getCode(),
                    DataScopeEnum.DEPT.getCode(),
                    DataScopeEnum.DEPT_AND_CHILD.getCode(),
                    DataScopeEnum.SELF.getCode()
            );
        }
        if (!authority.isHasValidRole()) {
            return Collections.singletonList(DataScopeEnum.SELF.getCode());
        }

        List<Integer> scopes = new ArrayList<>();
        boolean hasDepts = !CollectionUtils.isEmpty(authority.getAllowedDeptCodes());
        if (hasDepts) {
            scopes.add(DataScopeEnum.CUSTOM.getCode());
        }
        if (authority.isHasDeptScope()) {
            scopes.add(DataScopeEnum.DEPT.getCode());
        }
        if (authority.isHasDeptAndChildScope()) {
            scopes.add(DataScopeEnum.DEPT_AND_CHILD.getCode());
        }
        scopes.add(DataScopeEnum.SELF.getCode());
        return scopes;
    }

    /**
     * 校验非超管操作人是否有权管理/操作目标角色（其现有功能权限及数据范围不得超出操作人自身边界）。
     *
     * @param operator   操作人账号实体
     * @param targetRole 目标角色实体
     */
    public void assertRoleManageable(AccountEntity operator, RoleEntity targetRole) {
        if (targetRole == null) {
            throw new CustomException("角色不存在或已删除");
        }
        if (isSuperAdmin(operator)) {
            return;
        }
        OperatorAuthority authority = requireValidOperatorAuthority(operator);
        assertRoleWithinAuthority(authority, targetRole);
    }

    /**
     * 校验多个目标角色编码均合法且在操作人可分配/可管理范围内。
     *
     * @param operator        操作人账号实体
     * @param targetRoleCodes 目标角色编码集合
     */
    public void assertAssignableRoles(AccountEntity operator, Collection<String> targetRoleCodes) {
        if (CollectionUtils.isEmpty(targetRoleCodes)) {
            return;
        }
        List<RoleEntity> targetRoles = roleEntityRepository.findByCodeInAndDeleted(targetRoleCodes, GlobalConst.NOT);
        if (targetRoles.size() != targetRoleCodes.size()) {
            throw new CustomException("存在无效或已删除的角色编码");
        }
        if (isSuperAdmin(operator)) {
            return;
        }
        OperatorAuthority authority = requireValidOperatorAuthority(operator);
        for (RoleEntity targetRole : targetRoles) {
            assertRoleWithinAuthority(authority, targetRole);
        }
    }

    /**
     * 校验拟设置的数据权限范围与自定义部门列表未超出操作人自身数据权限范围。
     *
     * @param operator        操作人账号实体
     * @param targetDataScope 目标数据权限范围编码
     * @param targetDeptCodes 目标自定义部门编码列表
     */
    public void assertDataScopeWithinOperator(AccountEntity operator,
                                              Integer targetDataScope,
                                              Collection<String> targetDeptCodes) {
        if (isSuperAdmin(operator)) {
            return;
        }
        OperatorAuthority authority = requireValidOperatorAuthority(operator);
        assertScopeWithinAuthority(authority, targetDataScope, targetDeptCodes, "无权设置超出自身数据权限范围的配置");
    }

    /**
     * 校验非超管拟授予角色的权限编码均包含在操作人自身已拥有的功能权限内。
     *
     * @param operator        操作人账号实体
     * @param permissionCodes 待授予的权限编码集合
     */
    public void assertAssignablePermissions(AccountEntity operator, Collection<String> permissionCodes) {
        if (isSuperAdmin(operator) || CollectionUtils.isEmpty(permissionCodes)) {
            return;
        }
        OperatorAuthority authority = requireValidOperatorAuthority(operator);
        if (!authority.getPermissionCodes().containsAll(permissionCodes)) {
            throw new CustomException("无权分配超出自身功能权限的权限项");
        }
    }

    /**
     * 过滤出当前操作人可分配的角色列表（供下拉框使用）。
     *
     * @param operator 操作人账号实体
     * @param roles    全部未删除角色列表
     * @return 操作人可分配的角色列表
     */
    public List<RoleEntity> filterManageableRoles(AccountEntity operator, List<RoleEntity> roles) {
        if (CollectionUtils.isEmpty(roles) || isSuperAdmin(operator)) {
            return roles == null ? Collections.emptyList() : roles;
        }
        OperatorAuthority authority = resolveOperatorAuthority(operator);
        if (!authority.isHasValidRole()) {
            return Collections.emptyList();
        }
        List<RoleEntity> result = new ArrayList<>();
        for (RoleEntity role : roles) {
            if (isRoleWithinAuthority(authority, role)) {
                result.add(role);
            }
        }
        return result;
    }

    /**
     * 按操作人拥有的功能权限裁剪权限树（超管返回原树）。
     *
     * @param operator 操作人账号实体
     * @param tree     完整权限树
     * @return 裁剪后的权限树
     */
    public List<PermissionHolder> filterPermissionTree(AccountEntity operator, List<PermissionHolder> tree) {
        if (CollectionUtils.isEmpty(tree) || isSuperAdmin(operator)) {
            return tree == null ? Collections.emptyList() : tree;
        }
        OperatorAuthority authority = resolveOperatorAuthority(operator);
        if (CollectionUtils.isEmpty(authority.getPermissionCodes())) {
            return Collections.emptyList();
        }
        return filterPermissionNodes(tree, authority.getPermissionCodes());
    }

    /**
     * 过滤出操作人可见的叶子权限编码集合。
     *
     * @param operator  操作人账号实体
     * @param leafCodes 角色原叶子权限编码列表
     * @return 操作人可见的叶子权限编码列表
     */
    public List<String> filterLeafCodes(AccountEntity operator, List<String> leafCodes) {
        if (CollectionUtils.isEmpty(leafCodes) || isSuperAdmin(operator)) {
            return leafCodes == null ? Collections.emptyList() : leafCodes;
        }
        OperatorAuthority authority = resolveOperatorAuthority(operator);
        if (CollectionUtils.isEmpty(authority.getPermissionCodes())) {
            return Collections.emptyList();
        }
        List<String> filtered = new ArrayList<>();
        for (String code : leafCodes) {
            if (authority.getPermissionCodes().contains(code)) {
                filtered.add(code);
            }
        }
        return filtered;
    }

    private List<PermissionHolder> filterPermissionNodes(List<PermissionHolder> nodes, Set<String> allowedCodes) {
        List<PermissionHolder> result = new ArrayList<>();
        for (PermissionHolder node : nodes) {
            if (node == null) {
                continue;
            }
            List<PermissionHolder> filteredChildren = CollectionUtils.isEmpty(node.getChildren())
                    ? Collections.emptyList()
                    : filterPermissionNodes(node.getChildren(), allowedCodes);
            boolean selfAllowed = allowedCodes.contains(node.getCode());
            if (!selfAllowed && filteredChildren.isEmpty()) {
                continue;
            }
            PermissionHolder copy = node.copyWithoutChildren();
            if (!filteredChildren.isEmpty()) {
                copy.setChildren(new ArrayList<>(filteredChildren));
            }
            result.add(copy);
        }
        return result;
    }

    private OperatorAuthority requireValidOperatorAuthority(AccountEntity operator) {
        if (operator == null || StringUtils.isBlank(operator.getCode())) {
            throw new CustomException("未登录或无权执行该操作", 401);
        }
        OperatorAuthority authority = resolveOperatorAuthority(operator);
        if (!authority.isHasValidRole()) {
            throw new CustomException("当前账号未绑定有效角色，无权执行角色授权操作");
        }
        return authority;
    }

    private void assertRoleWithinAuthority(OperatorAuthority authority, RoleEntity targetRole) {
        List<String> targetPerms = rolePermissionLinkEntityRepository.findPermissionCodesByRoleCode(targetRole.getCode());
        if (!CollectionUtils.isEmpty(targetPerms) && !authority.getPermissionCodes().containsAll(targetPerms)) {
            throw new CustomException("无权操作超出自身功能权限的角色: " + targetRole.getName());
        }

        DataScopeEnum targetScope = DataScopeEnum.fromCode(targetRole.getDataScope());
        List<String> targetDeptCodes = targetScope == DataScopeEnum.CUSTOM
                ? roleDeptLinkEntityRepository.findDistinctDeptCodesByRoleCodeAndDeleted(targetRole.getCode(), GlobalConst.NOT)
                : Collections.emptyList();
        assertScopeWithinAuthority(
                authority,
                targetRole.getDataScope(),
                targetDeptCodes,
                "无权操作超出自身数据权限范围的角色: " + targetRole.getName()
        );
    }

    private boolean isRoleWithinAuthority(OperatorAuthority authority, RoleEntity targetRole) {
        List<String> targetPerms = rolePermissionLinkEntityRepository.findPermissionCodesByRoleCode(targetRole.getCode());
        if (!CollectionUtils.isEmpty(targetPerms) && !authority.getPermissionCodes().containsAll(targetPerms)) {
            return false;
        }
        DataScopeEnum targetScope = DataScopeEnum.fromCode(targetRole.getDataScope());
        if (authority.isHasAllScope()) {
            return true;
        }
        if (targetScope == DataScopeEnum.ALL) {
            return false;
        }
        if (targetScope == DataScopeEnum.DEPT_AND_CHILD && !authority.isHasDeptAndChildScope()) {
            return false;
        }
        if (targetScope == DataScopeEnum.DEPT && !authority.isHasDeptScope()) {
            return false;
        }
        if (targetScope == DataScopeEnum.CUSTOM) {
            if (CollectionUtils.isEmpty(authority.getAllowedDeptCodes())) {
                return false;
            }
            List<String> targetDeptCodes = roleDeptLinkEntityRepository
                    .findDistinctDeptCodesByRoleCodeAndDeleted(targetRole.getCode(), GlobalConst.NOT);
            return CollectionUtils.isEmpty(targetDeptCodes)
                    || authority.getAllowedDeptCodes().containsAll(targetDeptCodes);
        }
        return true;
    }

    private void assertScopeWithinAuthority(OperatorAuthority authority,
                                            Integer targetDataScope,
                                            Collection<String> targetDeptCodes,
                                            String errorMessage) {
        if (authority.isHasAllScope()) {
            return;
        }
        DataScopeEnum targetScope = DataScopeEnum.fromCode(targetDataScope);
        if (targetScope == DataScopeEnum.ALL) {
            throw new CustomException(errorMessage);
        }
        if (targetScope == DataScopeEnum.DEPT_AND_CHILD && !authority.isHasDeptAndChildScope()) {
            throw new CustomException(errorMessage);
        }
        if (targetScope == DataScopeEnum.DEPT && !authority.isHasDeptScope()) {
            throw new CustomException(errorMessage);
        }
        if (targetScope == DataScopeEnum.CUSTOM) {
            if (CollectionUtils.isEmpty(authority.getAllowedDeptCodes())) {
                throw new CustomException(errorMessage);
            }
            if (!CollectionUtils.isEmpty(targetDeptCodes)
                    && !authority.getAllowedDeptCodes().containsAll(targetDeptCodes)) {
                throw new CustomException(errorMessage);
            }
        }
    }

    /**
     * 操作人权限边界摘要。
     */
    public static class OperatorAuthority {
        private final boolean superAdmin;
        private final boolean hasValidRole;
        private final Set<String> permissionCodes;
        private final boolean hasAllScope;
        private final boolean hasDeptAndChildScope;
        private final boolean hasDeptScope;
        private final boolean hasCustomScope;
        private final Set<String> allowedDeptCodes;

        public OperatorAuthority(boolean superAdmin,
                                 boolean hasValidRole,
                                 Set<String> permissionCodes,
                                 boolean hasAllScope,
                                 boolean hasDeptAndChildScope,
                                 boolean hasDeptScope,
                                 boolean hasCustomScope,
                                 Set<String> allowedDeptCodes) {
            this.superAdmin = superAdmin;
            this.hasValidRole = hasValidRole;
            this.permissionCodes = permissionCodes == null ? Collections.emptySet() : permissionCodes;
            this.hasAllScope = hasAllScope;
            this.hasDeptAndChildScope = hasDeptAndChildScope;
            this.hasDeptScope = hasDeptScope;
            this.hasCustomScope = hasCustomScope;
            this.allowedDeptCodes = allowedDeptCodes == null ? Collections.emptySet() : allowedDeptCodes;
        }

        public static OperatorAuthority superAdmin() {
            return new OperatorAuthority(true, true, Collections.emptySet(), true, true, true, true, Collections.emptySet());
        }

        public static OperatorAuthority empty() {
            return new OperatorAuthority(false, false, Collections.emptySet(), false, false, false, false, Collections.emptySet());
        }

        public boolean isSuperAdmin() {
            return superAdmin;
        }

        public boolean isHasValidRole() {
            return hasValidRole;
        }

        public Set<String> getPermissionCodes() {
            return permissionCodes;
        }

        public boolean isHasAllScope() {
            return hasAllScope;
        }

        public boolean isHasDeptAndChildScope() {
            return hasDeptAndChildScope;
        }

        public boolean isHasDeptScope() {
            return hasDeptScope;
        }

        public boolean isHasCustomScope() {
            return hasCustomScope;
        }

        public Set<String> getAllowedDeptCodes() {
            return allowedDeptCodes;
        }
    }
}
