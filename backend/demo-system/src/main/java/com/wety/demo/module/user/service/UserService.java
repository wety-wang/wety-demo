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
import com.wety.demo.common.datascope.DataScopeContext;
import com.wety.demo.core.datascope.DataScopeResolver;
import com.wety.demo.core.misc.AppThreadLocal;
import com.wety.demo.module.user.support.RolePermissionBoundarySupport;
import com.wety.demo.module.user.vo.AccountDetailVO;
import jakarta.annotation.Resource;
import jakarta.persistence.criteria.Predicate;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 当前账号与用户下拉选项服务。
 *
 * @author wety
 */
@Service
public class UserService {

    /** 下拉列表最大返回条数，避免无上限全表加载。 */
    private static final int MAX_DROPDOWN_SIZE = 500;

    @Resource
    private PermissionService permissionService;

    @Resource
    private AccountEntityRepository accountEntityRepository;

    @Resource
    private DeptEntityRepository deptEntityRepository;

    @Resource
    private DataScopeResolver dataScopeResolver;

    @Autowired(required = false)
    private AccountRoleLinkEntityRepository accountRoleLinkEntityRepository;

    @Autowired(required = false)
    private RoleEntityRepository roleEntityRepository;

    @Autowired(required = false)
    private RolePermissionBoundarySupport boundarySupport;

    /**
     * 查询当前登录账号详情、所属角色、数据范围能力摘要及权限编码列表。
     *
     * @return 当前账号详情 VO
     */
    public AccountDetailVO queryAccount() {
        AccountEntity accountEntity = AppThreadLocal.getInstance().getCurrentAccount();
        AccountDetailVO accountDetailVO = new AccountDetailVO(accountEntity);
        if (StringUtils.isNotBlank(accountEntity.getPrimaryDeptCode())) {
            deptEntityRepository.findByCodeAndDeleted(accountEntity.getPrimaryDeptCode(), GlobalConst.NOT)
                    .map(DeptEntity::getName)
                    .ifPresent(accountDetailVO::setPrimaryDeptName);
        }
        populateAccountRoles(accountEntity, accountDetailVO);
        accountDetailVO.setPermissionCodes(permissionService.listAccountPermission());
        populateDataScopeSummary(accountEntity, accountDetailVO);
        return accountDetailVO;
    }

    private void populateAccountRoles(AccountEntity accountEntity, AccountDetailVO detailVO) {
        if (accountEntity == null || StringUtils.isBlank(accountEntity.getCode())
                || accountRoleLinkEntityRepository == null || roleEntityRepository == null) {
            detailVO.setRoleCodes(Collections.emptyList());
            detailVO.setRoleNames("");
            return;
        }
        List<String> linkedRoleCodes = accountRoleLinkEntityRepository
                .findDistinctRoleCodesByAccountCode(accountEntity.getCode());
        if (CollectionUtils.isEmpty(linkedRoleCodes)) {
            detailVO.setRoleCodes(Collections.emptyList());
            detailVO.setRoleNames("");
            return;
        }
        List<RoleEntity> roles = roleEntityRepository.findByCodeInAndDeleted(linkedRoleCodes, GlobalConst.NOT);
        if (CollectionUtils.isEmpty(roles)) {
            detailVO.setRoleCodes(Collections.emptyList());
            detailVO.setRoleNames("");
            return;
        }
        detailVO.setRoleCodes(roles.stream().map(RoleEntity::getCode).collect(Collectors.toList()));
        detailVO.setRoleNames(roles.stream()
                .map(RoleEntity::getName)
                .filter(StringUtils::isNotBlank)
                .collect(Collectors.joining(",")));
    }

    private void populateDataScopeSummary(AccountEntity accountEntity, AccountDetailVO detailVO) {
        if (boundarySupport == null) {
            return;
        }
        RolePermissionBoundarySupport.OperatorAuthority authority = boundarySupport.resolveOperatorAuthority(accountEntity);
        boolean allScope = authority.isSuperAdmin() || authority.isHasAllScope();
        detailVO.setAllDataScope(allScope);
        detailVO.setAssignableDataScopes(boundarySupport.computeAssignableDataScopes(authority));
        detailVO.setAllowedDeptCodes(allScope
                ? Collections.emptyList()
                : new ArrayList<>(authority.getAllowedDeptCodes()));
    }

    /**
     * 查询当前账号可见的未删除账号（供操作日志等下拉选择使用）。
     *
     * @return 未删除账号列表
     */
    public List<CodeNameDTO> listAll() {
        return listAccount(null);
    }

    /**
     * 查询当前账号可见的未删除用户（供角色关联用户弹窗下拉使用）。
     *
     * @return 未删除用户列表
     */
    public List<CodeNameDTO> listUser() {
        return listAccount(null, null);
    }

    /**
     * 查询当前账号可见的未删除用户，并可选排除已关联指定角色的用户。
     *
     * @param excludeRoleCode 需要排除的角色编码（为空时不过滤）
     * @return 可选用户列表
     */
    public List<CodeNameDTO> listUserExcludingRole(String excludeRoleCode) {
        return listAccount(null, excludeRoleCode);
    }

    /**
     * 按类型查询当前账号数据权限范围内可见的未删除账号（限制最大条数，避免全表加载）。
     *
     * @param accountType 账号类型（可选）
     * @return 账号编码与姓名列表
     */
    public List<CodeNameDTO> listAccount(String accountType) {
        return listAccount(accountType, null);
    }

    private List<CodeNameDTO> listAccount(String accountType, String excludeRoleCode) {
        AccountEntity currentAccount = AppThreadLocal.getInstance().getCurrentAccount();
        DataScopeContext scopeContext = null;
        if (currentAccount != null && dataScopeResolver != null) {
            scopeContext = dataScopeResolver.resolve(currentAccount, "primaryDeptCode", "code");
            if (!scopeContext.isAll()
                    && CollectionUtils.isEmpty(scopeContext.getAllowedDeptCodes())
                    && (!scopeContext.isIncludeSelf() || StringUtils.isBlank(scopeContext.getCurrentUserCode()))) {
                return Collections.emptyList();
            }
        }

        Set<String> excludedCodes = Collections.emptySet();
        if (StringUtils.isNotBlank(excludeRoleCode) && accountRoleLinkEntityRepository != null) {
            List<String> boundCodes = accountRoleLinkEntityRepository
                    .findDistinctAccountCodesByRoleCode(excludeRoleCode.trim());
            if (!CollectionUtils.isEmpty(boundCodes)) {
                excludedCodes = new HashSet<>(boundCodes);
            }
        }

        final DataScopeContext activeScope = scopeContext;
        final Set<String> finalExcludedCodes = excludedCodes;
        Specification<AccountEntity> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("deleted"), GlobalConst.NOT));
            if (StringUtils.isNotBlank(accountType)) {
                predicates.add(cb.equal(root.get("type"), accountType));
            }
            if (!CollectionUtils.isEmpty(finalExcludedCodes)) {
                predicates.add(cb.not(root.get("code").in(finalExcludedCodes)));
            }
            if (activeScope != null && !activeScope.isAll()) {
                List<Predicate> scopeOr = new ArrayList<>();
                if (!CollectionUtils.isEmpty(activeScope.getAllowedDeptCodes())) {
                    scopeOr.add(root.get("primaryDeptCode").in(activeScope.getAllowedDeptCodes()));
                }
                if (activeScope.isIncludeSelf() && StringUtils.isNotBlank(activeScope.getCurrentUserCode())) {
                    scopeOr.add(cb.equal(root.get("code"), activeScope.getCurrentUserCode()));
                }
                if (!scopeOr.isEmpty()) {
                    predicates.add(cb.or(scopeOr.toArray(new Predicate[0])));
                }
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Pageable limitPageable = PageRequest.of(0, MAX_DROPDOWN_SIZE, Sort.by(Sort.Order.asc("id")));
        List<AccountEntity> accountEntityList = accountEntityRepository.findAll(spec, limitPageable).getContent();
        return accountEntityList.stream()
                .map(account -> {
                    CodeNameDTO codeNameDTO = new CodeNameDTO();
                    codeNameDTO.setCode(account.getCode());
                    codeNameDTO.setName(account.getUserName());
                    return codeNameDTO;
                })
                .collect(Collectors.toList());
    }
}
