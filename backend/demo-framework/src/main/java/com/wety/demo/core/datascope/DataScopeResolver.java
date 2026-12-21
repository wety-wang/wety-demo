package com.wety.demo.core.datascope;

import com.wety.demo.common.constant.AccountTypeConst;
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
import jakarta.annotation.Resource;
import org.apache.commons.lang3.StringUtils;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;

/**
 * 数据权限解析器。
 *
 * <p>根据账号身份及其拥有的全部有效角色，按“并集（最大权限优先）”规则计算可见部门集合与本人权限标记。</p>
 */
@Component
public class DataScopeResolver {

    /** 启用部门缓存键（存于 {@code deptTree} 缓存命名空间，随部门增删改自动失效）。 */
    private static final String CACHE_KEY_ACTIVE_DEPTS = "activeDepts";

    @Resource
    private AccountRoleLinkEntityRepository accountRoleLinkEntityRepository;

    @Resource
    private RoleEntityRepository roleEntityRepository;

    @Resource
    private AccountDeptLinkEntityRepository accountDeptLinkEntityRepository;

    @Resource
    private DeptEntityRepository deptEntityRepository;

    @Resource
    private RoleDeptLinkEntityRepository roleDeptLinkEntityRepository;

    @Resource
    private CacheManager cacheManager;

    /**
     * 解析指定账号在目标字段配置下的数据权限上下文。
     *
     * @param account   当前登录账号
     * @param deptField 实体部门属性名
     * @param userField 实体用户属性名
     * @return 解析后的数据权限上下文
     */
    public DataScopeContext resolve(AccountEntity account, String deptField, String userField) {
        if (account == null || StringUtils.isBlank(account.getCode())) {
            return DataScopeContext.empty(null, deptField, userField);
        }

        String currentUserCode = account.getCode();
        // 内置超级管理员（兼容存量 type=admin 账号）默认拥有全部数据权限
        if (isSuperAdmin(account)) {
            return DataScopeContext.all(currentUserCode, deptField, userField);
        }

        List<String> roleCodes = accountRoleLinkEntityRepository.findDistinctRoleCodesByAccountCode(currentUserCode);
        if (CollectionUtils.isEmpty(roleCodes)) {
            return buildSelfOnlyContext(currentUserCode, deptField, userField);
        }

        List<RoleEntity> roles = roleEntityRepository.findByCodeInAndDeleted(roleCodes, GlobalConst.NOT);
        if (CollectionUtils.isEmpty(roles)) {
            return buildSelfOnlyContext(currentUserCode, deptField, userField);
        }

        boolean needDept = false;
        boolean needDeptAndChild = false;
        boolean includeSelf = false;
        List<String> customRoleCodes = new ArrayList<>();

        for (RoleEntity role : roles) {
            DataScopeEnum scope = DataScopeEnum.fromCode(role.getDataScope());
            if (scope == DataScopeEnum.ALL) {
                return DataScopeContext.all(currentUserCode, deptField, userField);
            } else if (scope == DataScopeEnum.CUSTOM) {
                customRoleCodes.add(role.getCode());
            } else if (scope == DataScopeEnum.DEPT) {
                needDept = true;
            } else if (scope == DataScopeEnum.DEPT_AND_CHILD) {
                needDeptAndChild = true;
            } else {
                includeSelf = true;
            }
        }

        Set<String> allowedDeptCodes = new LinkedHashSet<>();
        boolean needActiveDepts = !customRoleCodes.isEmpty() || needDept || needDeptAndChild;
        List<DeptEntity> activeDepts = needActiveDepts ? loadActiveDepts() : Collections.emptyList();
        Set<String> activeDeptCodeSet = extractActiveDeptCodes(activeDepts);

        // 1. 聚合所有 CUSTOM 角色的自定义部门（过滤已停用或已删除部门）
        if (!customRoleCodes.isEmpty()) {
            List<String> customDeptCodes = roleDeptLinkEntityRepository
                    .findDistinctDeptCodesByRoleCodeInAndDeleted(customRoleCodes, GlobalConst.NOT);
            if (!CollectionUtils.isEmpty(customDeptCodes)) {
                for (String deptCode : customDeptCodes) {
                    if (StringUtils.isNotBlank(deptCode) && activeDeptCodeSet.contains(deptCode)) {
                        allowedDeptCodes.add(deptCode);
                    }
                }
            }
        }

        // 2. 聚合本部门或本部门及以下（基于内存父子索引展开子孙部门，避免 N+1 查询）
        if (needDept || needDeptAndChild) {
            Set<String> userDeptCodes = resolveAccountDeptCodes(account);
            for (String deptCode : userDeptCodes) {
                if (activeDeptCodeSet.contains(deptCode)) {
                    allowedDeptCodes.add(deptCode);
                }
            }

            if (needDeptAndChild && !userDeptCodes.isEmpty()) {
                expandDescendantsInMemory(userDeptCodes, activeDepts, activeDeptCodeSet, allowedDeptCodes);
            }
        }

        DataScopeContext context = new DataScopeContext();
        context.setAll(false);
        context.setAllowedDeptCodes(allowedDeptCodes);
        context.setIncludeSelf(includeSelf);
        context.setCurrentUserCode(currentUserCode);
        context.setDeptField(deptField);
        context.setUserField(userField);
        return context;
    }

    /**
     * 一次性加载未删除且启用的部门列表，优先复用 {@code deptTree} 缓存。
     *
     * @return 启用且未删除的部门列表
     */
    @SuppressWarnings("unchecked")
    private List<DeptEntity> loadActiveDepts() {
        Cache cache = cacheManager != null ? cacheManager.getCache(CacheConfiguration.CACHE_DEPT_TREE) : null;
        if (cache != null) {
            List<DeptEntity> cached = cache.get(CACHE_KEY_ACTIVE_DEPTS, List.class);
            if (cached != null) {
                return cached;
            }
        }
        List<DeptEntity> activeDepts = deptEntityRepository.findAllByStatusAndDeleted(
                GlobalConst.DATA_STATUS_ENABLE, GlobalConst.NOT);
        List<DeptEntity> safeList = activeDepts == null ? Collections.emptyList() : activeDepts;
        if (cache != null) {
            cache.put(CACHE_KEY_ACTIVE_DEPTS, safeList);
        }
        return safeList;
    }

    private Set<String> extractActiveDeptCodes(List<DeptEntity> activeDepts) {
        if (CollectionUtils.isEmpty(activeDepts)) {
            return Collections.emptySet();
        }
        Set<String> codeSet = new HashSet<>(activeDepts.size() * 2);
        for (DeptEntity dept : activeDepts) {
            if (dept != null && StringUtils.isNotBlank(dept.getCode())) {
                codeSet.add(dept.getCode());
            }
        }
        return codeSet;
    }

    /**
     * 在内存中构建父子索引并通过 BFS 展开全部启用态子孙部门。
     */
    private void expandDescendantsInMemory(Set<String> seedDeptCodes,
                                           List<DeptEntity> activeDepts,
                                           Set<String> activeDeptCodeSet,
                                           Set<String> targetDeptCodes) {
        if (CollectionUtils.isEmpty(activeDepts)) {
            return;
        }
        Map<String, List<String>> childrenIndex = new HashMap<>();
        for (DeptEntity dept : activeDepts) {
            if (dept != null && StringUtils.isNotBlank(dept.getParentCode()) && StringUtils.isNotBlank(dept.getCode())) {
                childrenIndex.computeIfAbsent(dept.getParentCode(), k -> new ArrayList<>()).add(dept.getCode());
            }
        }

        Queue<String> queue = new ArrayDeque<>();
        Set<String> visited = new HashSet<>();
        for (String seed : seedDeptCodes) {
            if (StringUtils.isNotBlank(seed) && visited.add(seed)) {
                queue.offer(seed);
            }
        }

        while (!queue.isEmpty()) {
            String current = queue.poll();
            List<String> children = childrenIndex.get(current);
            if (CollectionUtils.isEmpty(children)) {
                continue;
            }
            for (String childCode : children) {
                if (activeDeptCodeSet.contains(childCode)) {
                    targetDeptCodes.add(childCode);
                }
                if (visited.add(childCode)) {
                    queue.offer(childCode);
                }
            }
        }
    }

    /**
     * 判断账号是否为内置超级管理员。
     *
     * @param account 账号实体
     * @return true 表示超管
     */
    private boolean isSuperAdmin(AccountEntity account) {
        return GlobalConst.YESI.equals(account.getSuperAdmin())
                || AccountTypeConst.ADMIN.equals(account.getType());
    }

    /**
     * 查询账号所属的全部有效部门编码；若关联表无记录，则回退使用账号上的主部门编码。
     *
     * @param account 账号实体
     * @return 部门编码集合
     */
    private Set<String> resolveAccountDeptCodes(AccountEntity account) {
        Set<String> deptCodes = new LinkedHashSet<>();
        List<String> linkedDeptCodes = accountDeptLinkEntityRepository
                .findDistinctDeptCodesByAccountCodeAndDeleted(account.getCode(), GlobalConst.NOT);
        if (!CollectionUtils.isEmpty(linkedDeptCodes)) {
            deptCodes.addAll(linkedDeptCodes);
        }
        if (StringUtils.isNotBlank(account.getPrimaryDeptCode())) {
            deptCodes.add(account.getPrimaryDeptCode());
        }
        return deptCodes;
    }

    /**
     * 构造仅本人数据权限上下文。
     */
    private DataScopeContext buildSelfOnlyContext(String currentUserCode, String deptField, String userField) {
        DataScopeContext context = new DataScopeContext();
        context.setAll(false);
        context.setAllowedDeptCodes(new LinkedHashSet<>());
        context.setIncludeSelf(true);
        context.setCurrentUserCode(currentUserCode);
        context.setDeptField(deptField);
        context.setUserField(userField);
        return context;
    }
}
