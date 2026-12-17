package com.wety.demo.module.user.service;

import com.wety.demo.common.constant.GlobalConst;
import com.wety.demo.common.dto.CodeNameDTO;
import com.wety.demo.common.entity.AccountEntity;
import com.wety.demo.common.entity.AccountEntityRepository;
import com.wety.demo.common.entity.DeptEntity;
import com.wety.demo.common.entity.DeptEntityRepository;
import com.wety.demo.core.datascope.DataScopeContext;
import com.wety.demo.core.datascope.DataScopeResolver;
import com.wety.demo.core.misc.AppThreadLocal;
import com.wety.demo.module.user.vo.AccountDetailVO;
import jakarta.annotation.Resource;
import jakarta.persistence.criteria.Predicate;
import org.apache.commons.lang3.StringUtils;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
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

    /**
     * 查询当前登录账号详情及其权限编码列表。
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
        accountDetailVO.setPermissionCodes(permissionService.listAccountPermission());
        return accountDetailVO;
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
        return listAccount(null);
    }

    /**
     * 按类型查询当前账号数据权限范围内可见的未删除账号（限制最大条数，避免全表加载）。
     *
     * @param accountType 账号类型（可选）
     * @return 账号编码与姓名列表
     */
    public List<CodeNameDTO> listAccount(String accountType) {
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

        final DataScopeContext activeScope = scopeContext;
        Specification<AccountEntity> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("deleted"), GlobalConst.NOT));
            if (StringUtils.isNotBlank(accountType)) {
                predicates.add(cb.equal(root.get("type"), accountType));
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
