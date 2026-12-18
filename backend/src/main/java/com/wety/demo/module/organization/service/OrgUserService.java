package com.wety.demo.module.organization.service;

import com.wety.demo.common.constant.GlobalConst;
import com.wety.demo.common.excel.ExcelImportResultVO;
import com.wety.demo.common.excel.ExcelImportRowErrorVO;
import com.wety.demo.module.organization.dto.OrgUserImportExcelVO;
import com.wety.demo.module.organization.vo.OrgUserExportExcelVO;
import com.wety.demo.module.system.service.SysDictService;
import com.wety.demo.module.system.vo.SysDictItemVO;
import com.wety.demo.common.entity.AccountDeptLinkEntity;
import com.wety.demo.common.entity.AccountDeptLinkEntityRepository;
import com.wety.demo.common.entity.AccountEntity;
import com.wety.demo.common.entity.AccountEntityRepository;
import com.wety.demo.common.entity.AccountPositionLinkEntity;
import com.wety.demo.common.entity.AccountPositionLinkEntityRepository;
import com.wety.demo.common.entity.AccountRoleLinkEntity;
import com.wety.demo.common.entity.AccountRoleLinkEntityRepository;
import com.wety.demo.common.entity.AccountSessionEntityRepository;
import com.wety.demo.common.entity.DeptEntity;
import com.wety.demo.common.entity.DeptEntityRepository;
import com.wety.demo.common.entity.PositionEntity;
import com.wety.demo.common.entity.PositionEntityRepository;
import com.wety.demo.common.entity.RoleDeptLinkEntityRepository;
import com.wety.demo.common.entity.RoleEntity;
import com.wety.demo.common.entity.RoleEntityRepository;
import com.wety.demo.common.entity.RolePermissionLinkEntityRepository;
import com.wety.demo.common.exception.CustomException;
import com.wety.demo.common.util.SM2Utils;
import com.wety.demo.common.util.UUIDGenerator;
import com.wety.demo.core.datascope.DataScope;
import com.wety.demo.core.datascope.DataScopeChecker;
import com.wety.demo.core.datascope.DataScopeContext;
import com.wety.demo.core.datascope.DataScopeEnum;
import com.wety.demo.core.datascope.DataScopeResolver;
import com.wety.demo.core.misc.AppThreadLocal;
import com.wety.demo.module.organization.dto.AccountCriteriaQuery;
import com.wety.demo.module.organization.dto.OrgUserAddDTO;
import com.wety.demo.module.organization.dto.OrgUserPageQueryDTO;
import com.wety.demo.module.organization.dto.OrgUserResetPasswordDTO;
import com.wety.demo.module.organization.dto.OrgUserStatusUpdateDTO;
import com.wety.demo.module.organization.dto.OrgUserUpdateDTO;
import com.wety.demo.module.organization.vo.OrgUserInfoVO;
import com.wety.demo.module.system.service.OnlineSessionService;
import com.wety.demo.module.system.service.SysConfigService;
import com.wety.demo.module.user.constant.AccountTypeConst;
import com.wety.demo.module.user.service.PermissionService;
import com.wety.demo.common.response.PageResult;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;

import jakarta.annotation.Resource;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 组织架构用户管理服务。
 *
 * <p>统一管理全部系统账号，集成角色数据权限自动过滤、单条防水平越权校验、
 * 主部门/多岗位/多角色关联同步及内置超级管理员安全边界保护。</p>
 */
@Service
@Transactional(readOnly = true)
public class OrgUserService {

    private static final Logger log = LoggerFactory.getLogger(OrgUserService.class);

    /** 启用状态（未禁用）。 */
    private static final Integer ACCOUNT_ENABLED = GlobalConst.NOT;

    /** 禁用状态。 */
    private static final Integer ACCOUNT_DISABLED = GlobalConst.YESI;

    /** 密码最小长度默认值与安全下限。 */
    private static final int PASSWORD_MIN_LENGTH = 6;

    /** 密码最大长度上限。 */
    private static final int PASSWORD_MAX_LENGTH = 32;

    /** 分页查询允许排序字段白名单。 */
    private static final Set<String> ALLOWED_SORT_COLUMNS = Set.of(
            "id", "code", "loginName", "userName", "disabled", "createTime", "updateTime"
    );

    @Resource
    private AccountEntityRepository accountEntityRepository;

    @Resource
    private DeptEntityRepository deptEntityRepository;

    @Resource
    private PositionEntityRepository positionEntityRepository;

    @Resource
    private RoleEntityRepository roleEntityRepository;

    @Resource
    private AccountDeptLinkEntityRepository accountDeptLinkEntityRepository;

    @Resource
    private AccountPositionLinkEntityRepository accountPositionLinkEntityRepository;

    @Resource
    private AccountRoleLinkEntityRepository accountRoleLinkEntityRepository;

    @Resource
    private RolePermissionLinkEntityRepository rolePermissionLinkEntityRepository;

    @Resource
    private RoleDeptLinkEntityRepository roleDeptLinkEntityRepository;

    @Resource
    private AccountSessionEntityRepository accountSessionEntityRepository;

    @Resource
    private DataScopeChecker dataScopeChecker;

    @Resource
    private DataScopeResolver dataScopeResolver;

    @Resource
    private PasswordEncoder passwordEncoder;

    @Resource
    private SysConfigService sysConfigService;

    @Resource
    private OnlineSessionService onlineSessionService;

    @Resource
    private SysDictService sysDictService;

    @Autowired(required = false)
    private PermissionService permissionService;

    /**
     * 分页查询用户列表（受数据权限引擎自动过滤）。
     *
     * @param queryDTO 分页与筛选参数
     * @return 用户分页结果（批量回填主部门、岗位及角色名称）
     */
    @DataScope(deptField = "primaryDeptCode", userField = "code")
    public PageResult<OrgUserInfoVO> listPageable(OrgUserPageQueryDTO queryDTO) {
        Pageable pageable = queryDTO.getPageableWithDefault(
                ALLOWED_SORT_COLUMNS,
                new Sort.Order(Sort.Direction.DESC, GlobalConst.SORT_CREATE_TIME),
                new Sort.Order(Sort.Direction.DESC, "id")
        );

        AccountCriteriaQuery criteria = new AccountCriteriaQuery();
        criteria.setDeleted(GlobalConst.NOT);
        criteria.setUserName(StringUtils.trimToNull(queryDTO.getUserName()));
        criteria.setLoginName(StringUtils.trimToNull(queryDTO.getLoginName()));
        criteria.setPhoneNumber(StringUtils.trimToNull(queryDTO.getPhoneNumber()));
        criteria.setEmail(StringUtils.trimToNull(queryDTO.getEmail()));
        criteria.setDisabled(queryDTO.getDisabled());

        // 部门树筛选：展开目标部门及其所有未删除子孙部门
        if (StringUtils.isNotBlank(queryDTO.getDeptCode())) {
            String targetDeptCode = queryDTO.getDeptCode().trim();
            Set<String> deptCodes = new LinkedHashSet<>();
            deptCodes.add(targetDeptCode);
            List<DeptEntity> descendants = deptEntityRepository
                    .findAllByAncestorsContainingAndDeleted("," + targetDeptCode + ",", GlobalConst.NOT);
            if (!CollectionUtils.isEmpty(descendants)) {
                for (DeptEntity descendant : descendants) {
                    deptCodes.add(descendant.getCode());
                }
            }
            criteria.setDeptCodes(deptCodes);
        }

        // 可选按岗位/角色筛选，求账号编码交集
        Set<String> filteredAccountCodes = null;
        if (StringUtils.isNotBlank(queryDTO.getPositionCode())) {
            List<String> posAccountCodes = accountPositionLinkEntityRepository
                    .findDistinctAccountCodesByPositionCodeAndDeleted(queryDTO.getPositionCode().trim(), GlobalConst.NOT);
            if (CollectionUtils.isEmpty(posAccountCodes)) {
                return PageResult.empty(pageable);
            }
            filteredAccountCodes = new LinkedHashSet<>(posAccountCodes);
        }
        if (StringUtils.isNotBlank(queryDTO.getRoleCode())) {
            List<String> roleAccountCodes = accountRoleLinkEntityRepository
                    .findDistinctAccountCodesByRoleCode(queryDTO.getRoleCode().trim());
            if (CollectionUtils.isEmpty(roleAccountCodes)) {
                return PageResult.empty(pageable);
            }
            if (filteredAccountCodes == null) {
                filteredAccountCodes = new LinkedHashSet<>(roleAccountCodes);
            } else {
                filteredAccountCodes.retainAll(roleAccountCodes);
                if (filteredAccountCodes.isEmpty()) {
                    return PageResult.empty(pageable);
                }
            }
        }
        if (filteredAccountCodes != null) {
            criteria.setAccountCodes(filteredAccountCodes);
        }

        Page<AccountEntity> entityPage = accountEntityRepository.findAll(criteria, pageable);
        List<OrgUserInfoVO> voList = batchConvertToVOs(entityPage.getContent());
        return PageResult.of(entityPage, voList);
    }

    /**
     * 查询用户详情（含数据权限防水平越权校验）。
     *
     * @param code 账号业务编码
     * @return 用户详情 VO
     */
    public OrgUserInfoVO query(String code) {
        if (StringUtils.isBlank(code)) {
            throw new CustomException("用户编码不能为空");
        }
        AccountEntity entity = getUndeletedAccount(code.trim());
        dataScopeChecker.assertAccessible(entity.getPrimaryDeptCode(), entity.getCode());
        return batchConvertToVOs(Collections.singletonList(entity)).get(0);
    }

    /**
     * 新增用户。
     *
     * <p>固定设置 {@code superAdmin = 0}、{@code deleted = 0}、{@code type = "normal"}，
     * 禁止通过接口提权创建超级管理员，并同步写入主部门、岗位和角色关联。</p>
     *
     * @param addDTO 新增用户参数
     */
    @Transactional(rollbackFor = Exception.class)
    public void add(OrgUserAddDTO addDTO) {
        if (addDTO == null || StringUtils.isBlank(addDTO.getLoginName())) {
            throw new CustomException("登录名不能为空");
        }
        if (StringUtils.isBlank(addDTO.getUserName())) {
            throw new CustomException("用户姓名不能为空");
        }
        if (StringUtils.isBlank(addDTO.getPassword())) {
            throw new CustomException("密码不能为空");
        }
        if (StringUtils.isBlank(addDTO.getPrimaryDeptCode())) {
            throw new CustomException("主部门编码不能为空");
        }
        String loginName = addDTO.getLoginName().trim();
        String userName = addDTO.getUserName().trim();
        String primaryDeptCode = addDTO.getPrimaryDeptCode().trim();

        if (accountEntityRepository.existsByLoginName(loginName)) {
            throw new CustomException("该登录名已存在");
        }

        // 校验主部门存在且在当前操作人数据权限范围内（超管不受限）
        deptEntityRepository.findByCodeAndDeleted(primaryDeptCode, GlobalConst.NOT)
                .orElseThrow(() -> new CustomException("所选主部门不存在或已删除"));
        AccountEntity currentAccount = AppThreadLocal.getInstance().getCurrentAccount();
        if (!isSuperAdmin(currentAccount)) {
            dataScopeChecker.assertAccessible(primaryDeptCode, null);
        }
        Set<String> normalizedRoleCodes = normalizeCodeList(addDTO.getRoleCodes());
        if (!isSuperAdmin(currentAccount) && !normalizedRoleCodes.isEmpty()) {
            assertAssignableRoles(currentAccount, normalizedRoleCodes);
        }

        Integer disabled = normalizeDisabled(addDTO.getDisabled(), ACCOUNT_ENABLED);
        String encodedPassword = encodeDecryptedPassword(addDTO.getPassword());
        Date now = new Date();

        AccountEntity entity = new AccountEntity();
        entity.setCode(UUIDGenerator.generatorUUID());
        entity.setLoginName(loginName);
        entity.setUserName(userName);
        entity.setPassword(encodedPassword);
        entity.setEmail(StringUtils.trimToNull(addDTO.getEmail()));
        entity.setPhoneNumber(StringUtils.trimToNull(addDTO.getPhoneNumber()));
        entity.setDisabled(disabled);
        entity.setType(AccountTypeConst.NORMAL);
        entity.setSuperAdmin(GlobalConst.NOT);
        entity.setPrimaryDeptCode(primaryDeptCode);
        entity.setCreateUser(currentAccount != null ? currentAccount.getCode() : null);
        entity.setDeleted(GlobalConst.NOT);
        entity.setCreateTime(now);
        entity.setUpdateTime(now);

        accountEntityRepository.save(entity);

        // 同步主部门、多岗位、多角色关联
        syncPrimaryDeptLink(entity.getCode(), primaryDeptCode, now);
        syncPositionLinks(entity.getCode(), addDTO.getPositionCodes(), now);
        syncRoleLinks(entity.getCode(), addDTO.getRoleCodes());

        log.info("新增用户成功，code: {}, loginName: {}, primaryDeptCode: {}",
                entity.getCode(), loginName, primaryDeptCode);
    }

    /**
     * 修改用户。
     *
     * @param updateDTO 修改用户参数
     */
    @Transactional(rollbackFor = Exception.class)
    public void update(OrgUserUpdateDTO updateDTO) {
        if (updateDTO == null || StringUtils.isBlank(updateDTO.getCode())) {
            throw new CustomException("用户编码不能为空");
        }
        if (StringUtils.isBlank(updateDTO.getUserName())) {
            throw new CustomException("用户姓名不能为空");
        }
        if (StringUtils.isBlank(updateDTO.getPrimaryDeptCode())) {
            throw new CustomException("主部门编码不能为空");
        }
        String code = updateDTO.getCode().trim();
        String primaryDeptCode = updateDTO.getPrimaryDeptCode().trim();

        AccountEntity entity = getUndeletedAccount(code);
        dataScopeChecker.assertAccessible(entity.getPrimaryDeptCode(), entity.getCode());

        AccountEntity currentAccount = AppThreadLocal.getInstance().getCurrentAccount();
        if (isSuperAdmin(entity) && !isSuperAdmin(currentAccount)) {
            throw new CustomException("无权修改超级管理员账号");
        }

        deptEntityRepository.findByCodeAndDeleted(primaryDeptCode, GlobalConst.NOT)
                .orElseThrow(() -> new CustomException("所选主部门不存在或已删除"));
        if (!isSuperAdmin(currentAccount) && !primaryDeptCode.equals(entity.getPrimaryDeptCode())) {
            dataScopeChecker.assertAccessible(primaryDeptCode, entity.getCode());
        }

        boolean isSelfUpdate = currentAccount != null && entity.getCode().equals(currentAccount.getCode());
        Set<String> normalizedRoleCodes = normalizeCodeList(updateDTO.getRoleCodes());
        if (!isSuperAdmin(currentAccount)) {
            if (isSelfUpdate) {
                // 非超管修改自身信息时，禁止篡改自身角色列表；未传或保持一致时保留原角色
                if (updateDTO.getRoleCodes() != null) {
                    List<String> existingRoleCodes = accountRoleLinkEntityRepository
                            .findDistinctRoleCodesByAccountCode(entity.getCode());
                    Set<String> existingSet = existingRoleCodes == null
                            ? Collections.emptySet()
                            : new LinkedHashSet<>(existingRoleCodes);
                    if (!existingSet.equals(normalizedRoleCodes)) {
                        throw new CustomException("禁止修改当前登录账号的角色");
                    }
                }
            } else if (!normalizedRoleCodes.isEmpty()) {
                assertAssignableRoles(currentAccount, normalizedRoleCodes);
            }
        }

        Date now = new Date();
        entity.setUserName(updateDTO.getUserName().trim());
        entity.setEmail(StringUtils.trimToNull(updateDTO.getEmail()));
        entity.setPhoneNumber(StringUtils.trimToNull(updateDTO.getPhoneNumber()));
        entity.setPrimaryDeptCode(primaryDeptCode);
        entity.setUpdateTime(now);
        accountEntityRepository.save(entity);

        // 同步主部门、岗位及角色关联（非超管修改自身时跳过角色覆盖，防止自提权）
        syncPrimaryDeptLink(entity.getCode(), primaryDeptCode, now);
        syncPositionLinks(entity.getCode(), updateDTO.getPositionCodes(), now);
        if (isSuperAdmin(currentAccount) || !isSelfUpdate) {
            syncRoleLinks(entity.getCode(), updateDTO.getRoleCodes());
        }

        log.info("修改用户成功，code: {}, primaryDeptCode: {}", code, primaryDeptCode);
    }

    /**
     * 软删除用户并清理其关联关系与登录会话。
     *
     * @param code 账号业务编码
     */
    @Transactional(rollbackFor = Exception.class)
    public void delete(String code) {
        if (StringUtils.isBlank(code)) {
            throw new CustomException("用户编码不能为空");
        }
        AccountEntity entity = getUndeletedAccount(code.trim());
        dataScopeChecker.assertAccessible(entity.getPrimaryDeptCode(), entity.getCode());

        if (isSuperAdmin(entity)) {
            throw new CustomException("内置超级管理员不允许删除");
        }
        AccountEntity currentAccount = AppThreadLocal.getInstance().getCurrentAccount();
        if (currentAccount != null && entity.getCode().equals(currentAccount.getCode())) {
            throw new CustomException("不允许删除当前登录账号");
        }

        entity.setDeleted(GlobalConst.YESI);
        entity.setUpdateTime(new Date());
        accountEntityRepository.save(entity);

        // 清理部门/岗位/角色关联及登录会话
        accountDeptLinkEntityRepository.deleteByAccountCode(entity.getCode());
        accountPositionLinkEntityRepository.deleteByAccountCode(entity.getCode());
        accountRoleLinkEntityRepository.deleteByAccountCode(entity.getCode());
        invalidateUserSessions(entity.getCode());

        log.info("软删除用户成功，code: {}", entity.getCode());
    }

    /**
     * 启停用户（禁用时清除登录会话强制下线）。
     *
     * @param statusUpdateDTO 启停参数
     */
    @Transactional(rollbackFor = Exception.class)
    public void updateStatus(OrgUserStatusUpdateDTO statusUpdateDTO) {
        if (statusUpdateDTO == null || StringUtils.isBlank(statusUpdateDTO.getCode())) {
            throw new CustomException("用户编码不能为空");
        }
        Integer targetDisabled = normalizeDisabled(statusUpdateDTO.getDisabled(), null);
        AccountEntity entity = getUndeletedAccount(statusUpdateDTO.getCode().trim());
        dataScopeChecker.assertAccessible(entity.getPrimaryDeptCode(), entity.getCode());

        AccountEntity currentAccount = AppThreadLocal.getInstance().getCurrentAccount();
        if (isSuperAdmin(entity) && !isSuperAdmin(currentAccount)) {
            throw new CustomException("无权操作超级管理员账号");
        }
        if (ACCOUNT_DISABLED.equals(targetDisabled)) {
            if (isSuperAdmin(entity)) {
                throw new CustomException("内置超级管理员不允许禁用");
            }
            if (currentAccount != null && entity.getCode().equals(currentAccount.getCode())) {
                throw new CustomException("不允许禁用当前登录账号");
            }
        }

        entity.setDisabled(targetDisabled);
        entity.setUpdateTime(new Date());
        accountEntityRepository.save(entity);

        if (ACCOUNT_DISABLED.equals(targetDisabled)) {
            invalidateUserSessions(entity.getCode());
        }

        log.info("更新用户状态成功，code: {}, disabled: {}", entity.getCode(), targetDisabled);
    }

    /**
     * 重置用户密码。
     *
     * @param resetDTO 重置密码参数
     */
    @Transactional(rollbackFor = Exception.class)
    public void resetPassword(OrgUserResetPasswordDTO resetDTO) {
        if (resetDTO == null || StringUtils.isBlank(resetDTO.getCode())) {
            throw new CustomException("用户编码不能为空");
        }
        if (StringUtils.isBlank(resetDTO.getNewPassword())) {
            throw new CustomException("新密码不能为空");
        }
        AccountEntity entity = getUndeletedAccount(resetDTO.getCode().trim());
        dataScopeChecker.assertAccessible(entity.getPrimaryDeptCode(), entity.getCode());

        AccountEntity currentAccount = AppThreadLocal.getInstance().getCurrentAccount();
        if (isSuperAdmin(entity) && !isSuperAdmin(currentAccount)) {
            throw new CustomException("无权重置超级管理员密码");
        }

        entity.setPassword(encodeDecryptedPassword(resetDTO.getNewPassword()));
        entity.setUpdateTime(new Date());
        accountEntityRepository.save(entity);

        // 重置密码后清除目标账号会话，要求使用新密码重新登录
        invalidateUserSessions(entity.getCode());
        log.info("重置用户密码成功，code: {}", entity.getCode());
    }

    private void invalidateUserSessions(String accountCode) {
        if (permissionService != null) {
            permissionService.evictAccountPermission(accountCode);
        }
        if (onlineSessionService != null) {
            onlineSessionService.invalidateByAccountCode(accountCode);
            return;
        }
        accountSessionEntityRepository.deleteByAccountCode(accountCode);
    }

    /**
     * 批量将账号实体转换为展示 VO，批量回填主部门、岗位和角色信息，避免 N+1 查询。
     */
    private List<OrgUserInfoVO> batchConvertToVOs(List<AccountEntity> accounts) {
        if (CollectionUtils.isEmpty(accounts)) {
            return Collections.emptyList();
        }

        List<String> accountCodes = new ArrayList<>(accounts.size());
        Set<String> deptCodes = new HashSet<>();
        for (AccountEntity account : accounts) {
            accountCodes.add(account.getCode());
            if (StringUtils.isNotBlank(account.getPrimaryDeptCode())) {
                deptCodes.add(account.getPrimaryDeptCode());
            }
        }

        // 1. 批量加载主部门名称
        Map<String, String> deptNameMap = new HashMap<>();
        if (!deptCodes.isEmpty()) {
            List<DeptEntity> depts = deptEntityRepository.findAllByCodeInAndDeleted(deptCodes, GlobalConst.NOT);
            for (DeptEntity dept : depts) {
                deptNameMap.put(dept.getCode(), dept.getName());
            }
        }

        // 2. 批量加载账号岗位关联与岗位名称
        List<AccountPositionLinkEntity> positionLinks = accountPositionLinkEntityRepository
                .findAllByAccountCodeInAndDeleted(accountCodes, GlobalConst.NOT);
        Map<String, List<String>> accountPositionCodesMap = new HashMap<>();
        Set<String> allPositionCodes = new HashSet<>();
        for (AccountPositionLinkEntity link : positionLinks) {
            accountPositionCodesMap.computeIfAbsent(link.getAccountCode(), k -> new ArrayList<>())
                    .add(link.getPositionCode());
            allPositionCodes.add(link.getPositionCode());
        }
        Map<String, String> positionNameMap = new HashMap<>();
        if (!allPositionCodes.isEmpty()) {
            List<PositionEntity> positions = positionEntityRepository
                    .findAllByCodeInAndDeleted(allPositionCodes, GlobalConst.NOT);
            for (PositionEntity position : positions) {
                positionNameMap.put(position.getCode(), position.getName());
            }
        }

        // 3. 批量加载账号角色关联与角色名称
        List<AccountRoleLinkEntity> roleLinks = accountRoleLinkEntityRepository.findAllByAccountCodeIn(accountCodes);
        Map<String, List<String>> accountRoleCodesMap = new HashMap<>();
        Set<String> allRoleCodes = new HashSet<>();
        for (AccountRoleLinkEntity link : roleLinks) {
            accountRoleCodesMap.computeIfAbsent(link.getAccountCode(), k -> new ArrayList<>())
                    .add(link.getRoleCode());
            allRoleCodes.add(link.getRoleCode());
        }
        Map<String, String> roleNameMap = new HashMap<>();
        if (!allRoleCodes.isEmpty()) {
            List<RoleEntity> roles = roleEntityRepository.findByCodeInAndDeleted(allRoleCodes, GlobalConst.NOT);
            for (RoleEntity role : roles) {
                roleNameMap.put(role.getCode(), role.getName());
            }
        }

        // 4. 组装结果列表
        List<OrgUserInfoVO> result = new ArrayList<>(accounts.size());
        for (AccountEntity account : accounts) {
            OrgUserInfoVO vo = new OrgUserInfoVO(account);
            if (StringUtils.isNotBlank(account.getPrimaryDeptCode())) {
                vo.setPrimaryDeptName(deptNameMap.get(account.getPrimaryDeptCode()));
            }

            List<String> posCodes = accountPositionCodesMap.getOrDefault(account.getCode(), Collections.emptyList());
            List<String> validPosCodes = new ArrayList<>();
            List<String> validPosNames = new ArrayList<>();
            for (String posCode : posCodes) {
                String posName = positionNameMap.get(posCode);
                if (posName != null) {
                    validPosCodes.add(posCode);
                    validPosNames.add(posName);
                }
            }
            vo.setPositionCodes(validPosCodes);
            vo.setPositionNames(validPosNames);

            List<String> roleCodes = accountRoleCodesMap.getOrDefault(account.getCode(), Collections.emptyList());
            List<String> validRoleCodes = new ArrayList<>();
            List<String> validRoleNames = new ArrayList<>();
            for (String roleCode : roleCodes) {
                String roleName = roleNameMap.get(roleCode);
                if (roleName != null) {
                    validRoleCodes.add(roleCode);
                    validRoleNames.add(roleName);
                }
            }
            vo.setRoleCodes(validRoleCodes);
            vo.setRoleNames(validRoleNames);

            result.add(vo);
        }
        return result;
    }

    /**
     * 同步账号主部门关联记录（保留兼职部门 primaryFlag=0 与 leaderFlag，如新主部门原为兼职则直接提升为主部门）。
     */
    private void syncPrimaryDeptLink(String accountCode, String primaryDeptCode, Date now) {
        List<AccountDeptLinkEntity> existingLinks = accountDeptLinkEntityRepository
                .findAllByAccountCodeAndDeleted(accountCode, GlobalConst.NOT);
        AccountDeptLinkEntity targetLink = null;
        List<AccountDeptLinkEntity> oldPrimaryLinks = new ArrayList<>();
        if (!CollectionUtils.isEmpty(existingLinks)) {
            for (AccountDeptLinkEntity link : existingLinks) {
                if (primaryDeptCode.equals(link.getDeptCode())) {
                    targetLink = link;
                } else if (GlobalConst.YESI.equals(link.getPrimaryFlag())) {
                    oldPrimaryLinks.add(link);
                }
            }
        }
        if (!oldPrimaryLinks.isEmpty()) {
            accountDeptLinkEntityRepository.deleteAll(oldPrimaryLinks);
            accountDeptLinkEntityRepository.flush();
        }
        if (targetLink != null) {
            targetLink.setPrimaryFlag(GlobalConst.YESI);
            targetLink.setUpdateTime(now);
            accountDeptLinkEntityRepository.save(targetLink);
        } else {
            AccountDeptLinkEntity deptLink = new AccountDeptLinkEntity();
            deptLink.setCode(UUIDGenerator.generatorUUID());
            deptLink.setAccountCode(accountCode);
            deptLink.setDeptCode(primaryDeptCode);
            deptLink.setPrimaryFlag(GlobalConst.YESI);
            deptLink.setLeaderFlag(GlobalConst.NOT);
            deptLink.setCreateTime(now);
            deptLink.setUpdateTime(now);
            deptLink.setDeleted(GlobalConst.NOT);
            accountDeptLinkEntityRepository.save(deptLink);
        }
    }

    /**
     * 全量同步账号岗位关联记录。
     */
    private void syncPositionLinks(String accountCode, List<String> positionCodes, Date now) {
        accountPositionLinkEntityRepository.deleteByAccountCode(accountCode);
        accountPositionLinkEntityRepository.flush();

        Set<String> normalizedCodes = normalizeCodeList(positionCodes);
        if (normalizedCodes.isEmpty()) {
            return;
        }
        List<PositionEntity> validPositions = positionEntityRepository
                .findAllByCodeInAndDeleted(normalizedCodes, GlobalConst.NOT);
        if (validPositions.size() != normalizedCodes.size()) {
            throw new CustomException("存在无效或已删除的岗位编码");
        }

        List<AccountPositionLinkEntity> links = new ArrayList<>(normalizedCodes.size());
        for (String positionCode : normalizedCodes) {
            AccountPositionLinkEntity link = new AccountPositionLinkEntity();
            link.setCode(UUIDGenerator.generatorUUID());
            link.setAccountCode(accountCode);
            link.setPositionCode(positionCode);
            link.setCreateTime(now);
            link.setUpdateTime(now);
            link.setDeleted(GlobalConst.NOT);
            links.add(link);
        }
        accountPositionLinkEntityRepository.saveAll(links);
    }

    /**
     * 全量同步账号角色关联记录。
     */
    private void syncRoleLinks(String accountCode, List<String> roleCodes) {
        accountRoleLinkEntityRepository.deleteByAccountCode(accountCode);
        accountRoleLinkEntityRepository.flush();

        Set<String> normalizedCodes = normalizeCodeList(roleCodes);
        if (normalizedCodes.isEmpty()) {
            if (permissionService != null) {
                permissionService.evictAccountPermission(accountCode);
            }
            return;
        }
        List<RoleEntity> validRoles = roleEntityRepository.findByCodeInAndDeleted(normalizedCodes, GlobalConst.NOT);
        if (validRoles.size() != normalizedCodes.size()) {
            throw new CustomException("存在无效或已删除的角色编码");
        }

        List<AccountRoleLinkEntity> links = new ArrayList<>(normalizedCodes.size());
        for (String roleCode : normalizedCodes) {
            AccountRoleLinkEntity link = new AccountRoleLinkEntity();
            link.setAccountCode(accountCode);
            link.setRoleCode(roleCode);
            links.add(link);
        }
        accountRoleLinkEntityRepository.saveAll(links);
        if (permissionService != null) {
            permissionService.evictAccountPermission(accountCode);
        }
    }

    /**
     * 校验非超管操作人拟分配的角色未超出其自身功能权限及数据权限范围，防止角色垂直越权。
     */
    private void assertAssignableRoles(AccountEntity operator, Set<String> targetRoleCodes) {
        if (operator == null || StringUtils.isBlank(operator.getCode())) {
            throw new CustomException("未登录或无权分配角色", 401);
        }
        List<RoleEntity> targetRoles = roleEntityRepository.findByCodeInAndDeleted(targetRoleCodes, GlobalConst.NOT);
        if (targetRoles.size() != targetRoleCodes.size()) {
            throw new CustomException("存在无效或已删除的角色编码");
        }

        List<String> opRoleCodes = accountRoleLinkEntityRepository.findDistinctRoleCodesByAccountCode(operator.getCode());
        if (CollectionUtils.isEmpty(opRoleCodes)) {
            throw new CustomException("当前账号未绑定角色，无权分配目标角色");
        }
        List<RoleEntity> opRoles = roleEntityRepository.findByCodeInAndDeleted(opRoleCodes, GlobalConst.NOT);
        if (CollectionUtils.isEmpty(opRoles)) {
            throw new CustomException("当前账号无有效角色，无权分配目标角色");
        }

        List<String> opPermissionCodes = rolePermissionLinkEntityRepository.findPermissionCodesByRoleCodeIn(opRoleCodes);
        Set<String> opPermissionSet = opPermissionCodes == null ? Collections.emptySet() : new HashSet<>(opPermissionCodes);

        boolean opHasAllScope = false;
        boolean opHasDeptAndChildScope = false;
        boolean opHasDeptScope = false;
        for (RoleEntity opRole : opRoles) {
            DataScopeEnum opScope = DataScopeEnum.fromCode(opRole.getDataScope());
            if (opScope == DataScopeEnum.ALL) {
                opHasAllScope = true;
            } else if (opScope == DataScopeEnum.DEPT_AND_CHILD) {
                opHasDeptAndChildScope = true;
                opHasDeptScope = true;
            } else if (opScope == DataScopeEnum.DEPT) {
                opHasDeptScope = true;
            }
        }

        DataScopeContext opDataScopeContext = null;
        for (RoleEntity targetRole : targetRoles) {
            // 1. 目标角色的功能权限必须全部包含在操作人自身权限集合内
            List<String> targetPerms = rolePermissionLinkEntityRepository.findPermissionCodesByRoleCode(targetRole.getCode());
            if (!CollectionUtils.isEmpty(targetPerms) && !opPermissionSet.containsAll(targetPerms)) {
                throw new CustomException("无权分配超出自身功能权限的角色: " + targetRole.getName());
            }
            // 2. 目标角色的数据权限范围不能大于操作人自身的数据权限范围
            if (opHasAllScope) {
                continue;
            }
            DataScopeEnum targetScope = DataScopeEnum.fromCode(targetRole.getDataScope());
            if (targetScope == DataScopeEnum.ALL) {
                throw new CustomException("无权分配超出自身数据权限范围的角色: " + targetRole.getName());
            }
            if (targetScope == DataScopeEnum.DEPT_AND_CHILD && !opHasDeptAndChildScope) {
                throw new CustomException("无权分配超出自身数据权限范围的角色: " + targetRole.getName());
            }
            if (targetScope == DataScopeEnum.DEPT && !opHasDeptScope) {
                throw new CustomException("无权分配超出自身数据权限范围的角色: " + targetRole.getName());
            }
            if (targetScope == DataScopeEnum.CUSTOM) {
                List<String> targetDeptCodes = roleDeptLinkEntityRepository
                        .findDistinctDeptCodesByRoleCodeAndDeleted(targetRole.getCode(), GlobalConst.NOT);
                if (!CollectionUtils.isEmpty(targetDeptCodes)) {
                    if (opDataScopeContext == null) {
                        opDataScopeContext = dataScopeResolver.resolve(operator, "primaryDeptCode", "code");
                    }
                    if (!opDataScopeContext.isAll()
                            && !opDataScopeContext.getAllowedDeptCodes().containsAll(targetDeptCodes)) {
                        throw new CustomException("无权分配超出自身部门范围的自定义角色: " + targetRole.getName());
                    }
                }
            }
        }
    }

    /**
     * 去重并去除空白编码。
     */
    private Set<String> normalizeCodeList(List<String> codes) {
        if (CollectionUtils.isEmpty(codes)) {
            return Collections.emptySet();
        }
        Set<String> result = new LinkedHashSet<>();
        for (String code : codes) {
            if (StringUtils.isNotBlank(code)) {
                result.add(code.trim());
            }
        }
        return result;
    }

    /**
     * 解密前端传入的 SM2 密码并使用 BCrypt 哈希存储。
     */
    String encodeDecryptedPassword(String encryptedPassword) {
        String rawPassword;
        try {
            rawPassword = SM2Utils.decrypt(encryptedPassword);
        } catch (Exception ex) {
            log.warn("SM2 密码解密失败", ex);
            throw new CustomException("密码格式不正确，请重新输入");
        }
        if (StringUtils.isBlank(rawPassword)) {
            throw new CustomException("密码不能为空");
        }
        int minLength = getPasswordMinLength();
        if (rawPassword.length() < minLength || rawPassword.length() > PASSWORD_MAX_LENGTH) {
            throw new CustomException("密码长度必须在" + minLength + "到" + PASSWORD_MAX_LENGTH + "位之间");
        }
        PasswordEncoder encoder = passwordEncoder != null ? passwordEncoder : new BCryptPasswordEncoder();
        return encoder.encode(rawPassword);
    }

    private int getPasswordMinLength() {
        if (sysConfigService == null) {
            return PASSWORD_MIN_LENGTH;
        }
        return sysConfigService.getIntValue(
                SysConfigService.KEY_PASSWORD_MIN_LENGTH,
                PASSWORD_MIN_LENGTH,
                PASSWORD_MIN_LENGTH,
                PASSWORD_MAX_LENGTH
        );
    }

    /**
     * 查询未删除账号，不存在时抛出业务异常。
     */
    private AccountEntity getUndeletedAccount(String code) {
        return accountEntityRepository.findByCodeAndDeleted(code, GlobalConst.NOT)
                .orElseThrow(() -> new CustomException("用户不存在或已删除"));
    }

    /**
     * 校验并规范化禁用状态（仅允许 0 或 1）。
     */
    private Integer normalizeDisabled(Integer disabled, Integer defaultValue) {
        if (disabled == null) {
            if (defaultValue != null) {
                return defaultValue;
            }
            throw new CustomException("账号状态不能为空");
        }
        if (!ACCOUNT_ENABLED.equals(disabled) && !ACCOUNT_DISABLED.equals(disabled)) {
            throw new CustomException("非法的账号状态值，仅支持 0（启用）或 1（禁用）");
        }
        return disabled;
    }

    /**
     * 判断账号是否为内置超级管理员（兼容存量 type=admin）。
     */
    private boolean isSuperAdmin(AccountEntity account) {
        if (account == null) {
            return false;
        }
        return GlobalConst.YESI.equals(account.getSuperAdmin())
                || AccountTypeConst.ADMIN.equals(account.getType());
    }

    /**
     * 按筛选条件导出用户列表（受数据权限约束，单次最多导出 5000 条）。
     *
     * @param queryDTO 查询条件
     * @return 用户 Excel 导出列表
     */
    @DataScope(deptField = "primaryDeptCode", userField = "code")
    public List<OrgUserExportExcelVO> listExportUsers(OrgUserPageQueryDTO queryDTO) {
        OrgUserPageQueryDTO safeQuery = queryDTO != null ? queryDTO : new OrgUserPageQueryDTO();
        Map<String, String> statusMap = loadAccountStatusDictMap();
        List<OrgUserExportExcelVO> result = new ArrayList<>();
        int pageNum = 1;
        while (pageNum <= 25) {
            safeQuery.setPageNumber(pageNum);
            safeQuery.setPageSize(200);
            PageResult<OrgUserInfoVO> page = listPageable(safeQuery);
            for (OrgUserInfoVO vo : page.getContent()) {
                String statusKey = String.valueOf(vo.getDisabled());
                String label = statusMap.getOrDefault(statusKey, Integer.valueOf(1).equals(vo.getDisabled()) ? "禁用" : "正常");
                result.add(OrgUserExportExcelVO.from(vo, label));
            }
            if (!page.hasNext()) {
                break;
            }
            pageNum++;
        }
        return result;
    }

    /**
     * 批量导入组织用户（逐行校验，合法行入库，非法行汇总错误明细返回）。
     *
     * @param rows Excel 解析行集合
     * @return 导入汇总结果
     */
    @Transactional(rollbackFor = Exception.class)
    public ExcelImportResultVO importUsers(List<OrgUserImportExcelVO> rows) {
        ExcelImportResultVO result = new ExcelImportResultVO();
        if (CollectionUtils.isEmpty(rows)) {
            return result;
        }
        result.setTotalCount(rows.size());
        AccountEntity currentAccount = AppThreadLocal.getInstance().getCurrentAccount();
        int minLength = getPasswordMinLength();
        PasswordEncoder encoder = passwordEncoder != null ? passwordEncoder : new BCryptPasswordEncoder();

        int successCount = 0;
        for (int i = 0; i < rows.size(); i++) {
            int excelRowNum = i + 2;
            OrgUserImportExcelVO row = rows.get(i);
            try {
                if (row == null || StringUtils.isBlank(row.getLoginName())) {
                    throw new CustomException("登录名不能为空");
                }
                if (StringUtils.isBlank(row.getUserName())) {
                    throw new CustomException("用户姓名不能为空");
                }
                if (StringUtils.isBlank(row.getPassword())) {
                    throw new CustomException("初始密码不能为空");
                }
                if (StringUtils.isBlank(row.getPrimaryDeptCode())) {
                    throw new CustomException("主部门编码不能为空");
                }
                String loginName = row.getLoginName().trim();
                String userName = row.getUserName().trim();
                String rawPassword = row.getPassword().trim();
                String deptCode = row.getPrimaryDeptCode().trim();

                if (rawPassword.length() < minLength || rawPassword.length() > PASSWORD_MAX_LENGTH) {
                    throw new CustomException("密码长度必须在" + minLength + "到" + PASSWORD_MAX_LENGTH + "位之间");
                }
                if (accountEntityRepository.existsByLoginName(loginName)) {
                    throw new CustomException("登录名已存在：" + loginName);
                }
                deptEntityRepository.findByCodeAndDeleted(deptCode, GlobalConst.NOT)
                        .orElseThrow(() -> new CustomException("主部门编码不存在：" + deptCode));
                if (!isSuperAdmin(currentAccount)) {
                    dataScopeChecker.assertAccessible(deptCode, null);
                }

                Integer disabled = "禁用".equals(StringUtils.trimToEmpty(row.getStatusLabel()))
                        || "1".equals(StringUtils.trimToEmpty(row.getStatusLabel()))
                        ? ACCOUNT_DISABLED
                        : ACCOUNT_ENABLED;

                Date now = new Date();
                AccountEntity entity = new AccountEntity();
                entity.setCode(UUIDGenerator.generatorUUID());
                entity.setLoginName(loginName);
                entity.setUserName(userName);
                entity.setPassword(encoder.encode(rawPassword));
                entity.setEmail(StringUtils.trimToNull(row.getEmail()));
                entity.setPhoneNumber(StringUtils.trimToNull(row.getPhoneNumber()));
                entity.setDisabled(disabled);
                entity.setType(AccountTypeConst.NORMAL);
                entity.setSuperAdmin(GlobalConst.NOT);
                entity.setPrimaryDeptCode(deptCode);
                entity.setCreateUser(currentAccount != null ? currentAccount.getCode() : null);
                entity.setDeleted(GlobalConst.NOT);
                entity.setCreateTime(now);
                entity.setUpdateTime(now);
                accountEntityRepository.save(entity);
                syncPrimaryDeptLink(entity.getCode(), deptCode, now);
                successCount++;
            } catch (Exception ex) {
                result.getErrors().add(new ExcelImportRowErrorVO(excelRowNum, ex.getMessage()));
            }
        }
        result.setSuccessCount(successCount);
        result.setFailCount(result.getErrors().size());
        return result;
    }

    private Map<String, String> loadAccountStatusDictMap() {
        if (sysDictService == null) {
            return Collections.emptyMap();
        }
        try {
            List<SysDictItemVO> items = sysDictService.listByType("sys_account_disabled");
            if (CollectionUtils.isEmpty(items)) {
                return Collections.emptyMap();
            }
            Map<String, String> map = new HashMap<>();
            for (SysDictItemVO item : items) {
                map.put(item.getItemValue(), item.getItemLabel());
            }
            return map;
        } catch (Exception ex) {
            return Collections.emptyMap();
        }
    }
}
