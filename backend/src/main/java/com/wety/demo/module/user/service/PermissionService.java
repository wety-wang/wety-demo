package com.wety.demo.module.user.service;

import com.wety.demo.common.constant.GlobalConst;
import com.wety.demo.common.entity.AccountEntity;
import com.wety.demo.common.entity.AccountRoleLinkEntityRepository;
import com.wety.demo.common.entity.RoleEntity;
import com.wety.demo.common.entity.RoleEntityRepository;
import com.wety.demo.common.entity.RolePermissionLinkEntity;
import com.wety.demo.common.entity.RolePermissionLinkEntityRepository;
import com.wety.demo.common.exception.CustomException;
import com.wety.demo.core.annotation.PermissionHolder;
import com.wety.demo.core.authorization.PermissionCache;
import com.wety.demo.core.config.CacheConfiguration;
import com.wety.demo.core.misc.AppThreadLocal;
import com.wety.demo.module.user.constant.AccountTypeConst;
import com.wety.demo.module.user.support.RolePermissionBoundarySupport;
import com.wety.demo.module.user.vo.RolePermissionVO;
import jakarta.annotation.Resource;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;

import java.util.*;

/**
 * 权限查询、角色授权持久化与权限缓存管理服务。
 *
 * @author wety
 */
@Service
@Transactional(readOnly = true)
public class PermissionService {

    @Resource
    private RolePermissionLinkEntityRepository rolePermissionLinkEntityRepository;

    @Resource
    private RoleEntityRepository roleEntityRepository;

    @Resource
    private RoleService roleService;

    @Autowired(required = false)
    private AccountRoleLinkEntityRepository accountRoleLinkEntityRepository;

    @Autowired(required = false)
    private CacheManager cacheManager;

    @Autowired(required = false)
    private RolePermissionBoundarySupport boundarySupport;

    /**
     * 查询角色菜单权限树及已勾选叶子编码（非超管校验目标角色边界并裁剪为自身拥有的权限树）。
     *
     * @param roleCode 角色业务编码
     * @return 角色菜单权限信息
     */
    public RolePermissionVO queryRolePermission(String roleCode) {
        if (StringUtils.isBlank(roleCode)) {
            throw new CustomException("角色编码不能为空");
        }
        String trimmedRoleCode = roleCode.trim();
        RoleEntity roleEntity = roleEntityRepository.findByCodeAndDeleted(trimmedRoleCode, GlobalConst.NOT)
                .orElseThrow(() -> new CustomException("角色不存在或已删除"));

        AccountEntity operator = null;
        if (boundarySupport != null) {
            operator = boundarySupport.requireOperator();
            boundarySupport.assertRoleManageable(operator, roleEntity);
        }

        List<String> codes = listLeafPermissionCode(trimmedRoleCode);
        List<PermissionHolder> hierarchicalList = PermissionCache.getPermissionHierarchicalList();
        if (boundarySupport != null && operator != null) {
            codes = boundarySupport.filterLeafCodes(operator, codes);
            hierarchicalList = boundarySupport.filterPermissionTree(operator, hierarchicalList);
        }

        RolePermissionVO rolePermissionVO = new RolePermissionVO();
        rolePermissionVO.setCodes(codes);
        rolePermissionVO.setHierarchicalList(hierarchicalList);
        return rolePermissionVO;
    }

    /**
     * 查询指定账户拥有的全部权限叶子的集合
     *
     * @param roleCode 账户名
     * @return 叶子权限编码集合{00-00-00, 00-01-00}
     */
    public List<String> listLeafPermissionCode(String roleCode) {
        List<String> permissionCodes = rolePermissionLinkEntityRepository.findPermissionCodesByRoleCode(roleCode);
        Map<String, PermissionHolder> codePermissionMap = PermissionCache.getPermissionCodePermissionMap();
        Iterator<String> permissionCodeIterator = permissionCodes.iterator();
        while (permissionCodeIterator.hasNext()) {
            String permissionCode = permissionCodeIterator.next();
            PermissionHolder holder = codePermissionMap.get(permissionCode);
            // 权限编码的变更可能会导致用于已经关联的权限编码是无效的，这里做一下null判断
            if (holder == null) {
                continue;
            }
            // 非叶子权限去掉
            if (GlobalConst.NO.equals(holder.getLeafNode())) {
                permissionCodeIterator.remove();
            }
        }
        return permissionCodes;
    }

    /**
     * 修改/新增角色账户权限关联<br>
     * 简单的实现就是清空账户的权限关联然后重新插入关联<br>
     * 叶子结点的对应的父级结点也会被向上递归并作为角色的权限编码集合
     *
     * @param roleCode           账户唯一登录名
     * @param permissionCodeList 账户权限编码集合
     */
    @Transactional(rollbackFor = Exception.class, propagation = Propagation.REQUIRED)
    public void saveRolePermissions(String roleCode, List<String> permissionCodeList) {
        if (StringUtils.isBlank(roleCode)) {
            throw new CustomException("角色编码不能为空");
        }
        String trimmedRoleCode = roleCode.trim();
        RoleEntity roleEntity = roleEntityRepository.findByCodeAndDeleted(trimmedRoleCode, GlobalConst.NOT)
                .orElseThrow(() -> new CustomException("角色不存在或已删除"));

        AccountEntity operator = null;
        if (boundarySupport != null) {
            operator = boundarySupport.requireOperator();
            boundarySupport.assertRoleManageable(operator, roleEntity);
        }

        List<String> safeList = permissionCodeList == null ? Collections.emptyList() : permissionCodeList;
        Set<String> containingParentSet = new HashSet<>();
        for (String code : safeList) {
            if (StringUtils.isBlank(code)) {
                continue;
            }
            String trimmedCode = code.trim();
            containingParentSet.add(trimmedCode);
            addParentCodes(trimmedCode, containingParentSet);
        }
        if (boundarySupport != null && operator != null) {
            boundarySupport.assertAssignablePermissions(operator, containingParentSet);
        }
        rolePermissionLinkEntityRepository.deleteByRoleCode(trimmedRoleCode);
        rolePermissionLinkEntityRepository.flush();
        for (String permissionCode : containingParentSet) {
            RolePermissionLinkEntity rolePermissionLinkEntity = new RolePermissionLinkEntity();
            rolePermissionLinkEntity.setRoleCode(trimmedRoleCode);
            rolePermissionLinkEntity.setPermissionCode(permissionCode);
            rolePermissionLinkEntityRepository.save(rolePermissionLinkEntity);
        }
        evictAccountPermissionsByRoleCode(trimmedRoleCode);
    }

    /**
     * 将code的父级权限编码添加到集合中
     *
     * @param code                权限编码，eg:01-00-00
     * @param containingParentSet 收集权限编码的集合
     */
    private void addParentCodes(String code, Set<String> containingParentSet) {
        Map<String, PermissionHolder> codePermissionMap = PermissionCache.getPermissionCodePermissionMap();
        PermissionHolder permission = codePermissionMap.get(code);
        if (permission == null) {
            throw new CustomException("权限未定义: " + code);
        }
        if (permission.getParentCode() == null) {
            return;
        }
        PermissionHolder parentPermission = codePermissionMap.get(permission.getParentCode());
        if (parentPermission != null) {
            containingParentSet.add(parentPermission.getCode());
            addParentCodes(parentPermission.getCode(), containingParentSet);
        }
    }

    public List<String> listAccountPermission() {
        AccountEntity accountEntity = AppThreadLocal.getInstance().getCurrentAccount();
        return listAccountPermission(accountEntity);
    }

    /**
     * 查询指定账号拥有的全部权限编码（普通账号优先命中 {@code accountPermission} 缓存）。
     *
     * <p>内置超级管理员（superAdmin == 1）或兼容存量 admin 类型账号默认拥有全部权限。</p>
     *
     * @param accountEntity 账号实体
     * @return 权限编码列表
     */
    @SuppressWarnings("unchecked")
    public List<String> listAccountPermission(AccountEntity accountEntity) {
        if (accountEntity == null) {
            return Collections.emptyList();
        }
        if (Integer.valueOf(1).equals(accountEntity.getSuperAdmin())
                || AccountTypeConst.ADMIN.equals(accountEntity.getType())) {
            return new ArrayList<>(PermissionCache.getPermissionCodePermissionMap().keySet());
        }

        String accountCode = accountEntity.getCode();
        Cache permissionCache = getPermissionCache();
        if (permissionCache != null && StringUtils.isNotBlank(accountCode)) {
            List<String> cached = permissionCache.get(accountCode, List.class);
            if (cached != null) {
                return cached;
            }
        }

        List<String> roleCodes = roleService.listAllRoleCode(accountCode);
        List<String> permissionCodes;
        if (CollectionUtils.isEmpty(roleCodes)) {
            permissionCodes = Collections.emptyList();
        } else {
            List<String> rawCodes = rolePermissionLinkEntityRepository.findPermissionCodesByRoleCodeIn(roleCodes);
            permissionCodes = CollectionUtils.isEmpty(rawCodes)
                    ? Collections.emptyList()
                    : new ArrayList<>(new LinkedHashSet<>(rawCodes));
        }

        if (permissionCache != null && StringUtils.isNotBlank(accountCode)) {
            permissionCache.put(accountCode, new ArrayList<>(permissionCodes));
        }
        return permissionCodes;
    }

    /**
     * 淘汰指定账号的权限缓存。
     *
     * @param accountCode 账号业务编码
     */
    public void evictAccountPermission(String accountCode) {
        if (StringUtils.isBlank(accountCode)) {
            return;
        }
        Cache permissionCache = getPermissionCache();
        if (permissionCache != null) {
            permissionCache.evict(accountCode.trim());
        }
    }

    /**
     * 批量淘汰多个账号的权限缓存。
     *
     * @param accountCodes 账号业务编码集合
     */
    public void evictAccountPermissions(Collection<String> accountCodes) {
        if (CollectionUtils.isEmpty(accountCodes)) {
            return;
        }
        Cache permissionCache = getPermissionCache();
        if (permissionCache == null) {
            return;
        }
        for (String accountCode : accountCodes) {
            if (StringUtils.isNotBlank(accountCode)) {
                permissionCache.evict(accountCode.trim());
            }
        }
    }

    /**
     * 按角色编码淘汰其名下所有关联账号的权限缓存。
     *
     * @param roleCode 角色业务编码
     */
    public void evictAccountPermissionsByRoleCode(String roleCode) {
        if (StringUtils.isBlank(roleCode) || accountRoleLinkEntityRepository == null) {
            return;
        }
        List<String> accountCodes = accountRoleLinkEntityRepository.findDistinctAccountCodesByRoleCode(roleCode.trim());
        evictAccountPermissions(accountCodes);
    }

    private Cache getPermissionCache() {
        return cacheManager != null ? cacheManager.getCache(CacheConfiguration.CACHE_ACCOUNT_PERMISSION) : null;
    }

}
