package com.wety.demo.module.system.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.wety.demo.common.constant.GlobalConst;
import com.wety.demo.common.entity.AccountEntity;
import com.wety.demo.common.entity.SysConfigEntity;
import com.wety.demo.common.entity.SysConfigEntityRepository;
import com.wety.demo.common.exception.CustomException;
import com.wety.demo.common.response.PageResult;
import com.wety.demo.common.util.UUIDGenerator;
import com.wety.demo.core.config.CacheConfiguration;
import com.wety.demo.core.misc.AppThreadLocal;
import com.wety.demo.module.system.constant.SysConfigTypeEnum;
import com.wety.demo.module.system.dto.SysConfigAddDTO;
import com.wety.demo.module.system.dto.SysConfigPageQueryDTO;
import com.wety.demo.module.system.dto.SysConfigUpdateDTO;
import com.wety.demo.module.system.vo.SysConfigVO;
import jakarta.annotation.Resource;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

/**
 * 系统参数配置管理服务。
 *
 * <p>负责系统参数的分页查询、键名读取缓存、新增、修改与软删除（保护系统内置参数）。</p>
 */
@Service
@Transactional(readOnly = true)
public class SysConfigService {

    private static final Logger log = LoggerFactory.getLogger(SysConfigService.class);

    /** 系统名称参数键名。 */
    public static final String KEY_SITE_NAME = "sys.site.name";

    /** 登录验证码开关参数键名。 */
    public static final String KEY_LOGIN_CAPTCHA_ENABLED = "sys.login.captcha.enabled";

    /** 用户密码最小长度参数键名。 */
    public static final String KEY_PASSWORD_MIN_LENGTH = "sys.password.minLength";

    /** 登录 IP 白名单参数键名（英文逗号分隔的 IP/CIDR，留空表示不启用白名单限制）。 */
    public static final String KEY_SECURITY_IP_WHITELIST = "security.ip.whitelist";

    /** 登录 IP 黑名单参数键名（英文逗号分隔的 IP/CIDR，优先级高于白名单）。 */
    public static final String KEY_SECURITY_IP_BLACKLIST = "security.ip.blacklist";

    /** 登录会话超时时间（分钟）参数键名。 */
    public static final String KEY_SESSION_TIMEOUT_MINUTES = "sys.session.timeoutMinutes";

    /** 是否允许同一账号多端并发登录参数键名。 */
    public static final String KEY_SESSION_ALLOW_CONCURRENT = "sys.session.allowConcurrent";

    /** 连续登录失败最大尝试次数参数键名。 */
    public static final String KEY_LOGIN_FAIL_MAX_ATTEMPTS = "sys.login.failMaxAttempts";

    /** 连续登录失败锁定时长（分钟）参数键名。 */
    public static final String KEY_LOGIN_FAIL_LOCK_MINUTES = "sys.login.failLockMinutes";

    /** 会话超时最小分钟数。 */
    public static final int MIN_SESSION_TIMEOUT_MINUTES = 1;

    /** 会话超时最大分钟数（7 天）。 */
    public static final int MAX_SESSION_TIMEOUT_MINUTES = 10_080;

    /** 登录失败最大尝试次数下限。 */
    public static final int MIN_LOGIN_FAIL_ATTEMPTS = 1;

    /** 登录失败最大尝试次数上限。 */
    public static final int MAX_LOGIN_FAIL_ATTEMPTS = 100;

    /** 登录失败锁定时长最小分钟数。 */
    public static final int MIN_LOGIN_FAIL_LOCK_MINUTES = 1;

    /** 登录失败锁定时长最大分钟数（24 小时）。 */
    public static final int MAX_LOGIN_FAIL_LOCK_MINUTES = 1_440;

    /** 共享 JSON 校验器（仅用于校验 JSON 类型参数合法性）。 */
    private static final ObjectMapper JSON_VALIDATOR = new ObjectMapper();

    /** 非内置参数标识。 */
    private static final Integer BUILT_IN_NO = GlobalConst.NOT;

    /** 系统内置参数标识。 */
    private static final Integer BUILT_IN_YES = GlobalConst.YESI;

    /** 系统参数分页查询允许排序的字段白名单。 */
    private static final Set<String> ALLOWED_SORT_COLUMNS = Set.of(
            "id", "configKey", "configName", "configType", "builtIn", "createTime", "updateTime"
    );

    @Resource
    private SysConfigEntityRepository sysConfigEntityRepository;

    @Resource
    private CacheManager cacheManager;

    /**
     * 分页查询系统参数。
     *
     * @param queryDTO 查询参数
     * @return 系统参数分页结果
     */
    public PageResult<SysConfigVO> listPageable(SysConfigPageQueryDTO queryDTO) {
        queryDTO.setConfigKey(StringUtils.trimToNull(queryDTO.getConfigKey()));
        queryDTO.setConfigName(StringUtils.trimToNull(queryDTO.getConfigName()));
        queryDTO.setConfigType(StringUtils.trimToNull(queryDTO.getConfigType()));
        // 强制过滤软删除数据，防止外部篡改
        queryDTO.setDeleted(GlobalConst.NOT);
        Pageable pageable = queryDTO.getPageableWithDefault(
                ALLOWED_SORT_COLUMNS,
                new Sort.Order(Sort.Direction.DESC, GlobalConst.SORT_CREATE_TIME),
                new Sort.Order(Sort.Direction.DESC, "id")
        );
        return PageResult.of(sysConfigEntityRepository.findAll(queryDTO, pageable), SysConfigVO::new);
    }

    /**
     * 新增系统参数。
     *
     * @param addDTO 新增参数请求
     */
    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(cacheNames = CacheConfiguration.CACHE_SYS_CONFIG, allEntries = true)
    public void add(SysConfigAddDTO addDTO) {
        if (addDTO == null || StringUtils.isBlank(addDTO.getConfigKey())) {
            throw new CustomException("参数键名不能为空");
        }
        if (StringUtils.isBlank(addDTO.getConfigName())) {
            throw new CustomException("参数名称不能为空");
        }
        if (addDTO.getConfigValue() == null) {
            throw new CustomException("参数键值不能为空");
        }
        String configKey = addDTO.getConfigKey().trim();
        String configName = addDTO.getConfigName().trim();
        String configValue = addDTO.getConfigValue();
        validateLength(configKey, 100, "参数键名长度不能超过100");
        validateLength(configName, 100, "参数名称长度不能超过100");
        validateLength(configValue, 2000, "参数键值长度不能超过2000");

        if (sysConfigEntityRepository.existsByConfigKeyAndDeleted(configKey, GlobalConst.NOT)) {
            throw new CustomException("参数键名已存在");
        }

        SysConfigTypeEnum typeEnum = SysConfigTypeEnum.resolve(addDTO.getConfigType());
        if (typeEnum == null) {
            throw new CustomException("不支持的参数类型，仅支持 STRING/NUMBER/BOOLEAN/JSON");
        }
        String normalizedValue = validateAndNormalizeConfigValue(configKey, configValue, typeEnum);
        Integer builtIn = normalizeBuiltIn(addDTO.getBuiltIn(), BUILT_IN_NO);
        String currentUserCode = getCurrentAccountCode();
        LocalDateTime now = LocalDateTime.now();

        SysConfigEntity entity = new SysConfigEntity();
        entity.setCode(UUIDGenerator.generatorUUID());
        entity.setConfigKey(configKey);
        entity.setConfigName(configName);
        entity.setConfigValue(normalizedValue);
        entity.setConfigType(typeEnum.getCode());
        entity.setBuiltIn(builtIn);
        entity.setRemark(StringUtils.trimToNull(addDTO.getRemark()));
        entity.setCreateUser(currentUserCode);
        entity.setUpdateUser(currentUserCode);
        entity.setCreateTime(now);
        entity.setUpdateTime(now);
        entity.setDeleted(GlobalConst.NOT);

        sysConfigEntityRepository.save(entity);
        log.info("新增系统参数成功，code: {}, configKey: {}", entity.getCode(), configKey);
    }

    /**
     * 修改系统参数。
     *
     * @param updateDTO 修改参数请求
     */
    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(cacheNames = CacheConfiguration.CACHE_SYS_CONFIG, allEntries = true)
    public void update(SysConfigUpdateDTO updateDTO) {
        if (updateDTO == null || StringUtils.isBlank(updateDTO.getCode())) {
            throw new CustomException("参数业务编码不能为空");
        }
        if (StringUtils.isBlank(updateDTO.getConfigKey())) {
            throw new CustomException("参数键名不能为空");
        }
        if (StringUtils.isBlank(updateDTO.getConfigName())) {
            throw new CustomException("参数名称不能为空");
        }
        if (updateDTO.getConfigValue() == null) {
            throw new CustomException("参数键值不能为空");
        }
        String code = updateDTO.getCode().trim();
        String configKey = updateDTO.getConfigKey().trim();
        String configName = updateDTO.getConfigName().trim();
        String configValue = updateDTO.getConfigValue();
        validateLength(configKey, 100, "参数键名长度不能超过100");
        validateLength(configName, 100, "参数名称长度不能超过100");
        validateLength(configValue, 2000, "参数键值长度不能超过2000");

        SysConfigEntity entity = getUndeletedConfig(code);
        if (sysConfigEntityRepository.existsByConfigKeyAndDeletedAndCodeNot(configKey, GlobalConst.NOT, code)) {
            throw new CustomException("参数键名已存在");
        }

        SysConfigTypeEnum effectiveType = SysConfigTypeEnum.resolve(entity.getConfigType());
        if (StringUtils.isNotBlank(updateDTO.getConfigType())) {
            SysConfigTypeEnum typeEnum = SysConfigTypeEnum.resolve(updateDTO.getConfigType());
            if (typeEnum == null) {
                throw new CustomException("不支持的参数类型，仅支持 STRING/NUMBER/BOOLEAN/JSON");
            }
            effectiveType = typeEnum;
            entity.setConfigType(typeEnum.getCode());
        }
        if (effectiveType == null) {
            effectiveType = SysConfigTypeEnum.STRING;
        }
        String normalizedValue = validateAndNormalizeConfigValue(configKey, configValue, effectiveType);

        if (updateDTO.getBuiltIn() != null) {
            Integer targetBuiltIn = normalizeBuiltIn(updateDTO.getBuiltIn(), entity.getBuiltIn());
            // 防止通过修改内置标识绕过内置参数删除保护
            if (BUILT_IN_YES.equals(entity.getBuiltIn()) && !BUILT_IN_YES.equals(targetBuiltIn)) {
                throw new CustomException("系统内置参数不允许取消内置标识");
            }
            entity.setBuiltIn(targetBuiltIn);
        }

        entity.setConfigKey(configKey);
        entity.setConfigName(configName);
        entity.setConfigValue(normalizedValue);
        entity.setRemark(StringUtils.trimToNull(updateDTO.getRemark()));
        entity.setUpdateUser(getCurrentAccountCode());
        entity.setUpdateTime(LocalDateTime.now());

        sysConfigEntityRepository.save(entity);
        log.info("修改系统参数成功，code: {}, configKey: {}", code, configKey);
    }

    /**
     * 软删除系统参数；系统内置参数（{@code builtIn == 1}）禁止删除。
     *
     * @param code 参数业务编码
     */
    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(cacheNames = CacheConfiguration.CACHE_SYS_CONFIG, allEntries = true)
    public void delete(String code) {
        if (StringUtils.isBlank(code)) {
            throw new CustomException("参数业务编码不能为空");
        }
        SysConfigEntity entity = getUndeletedConfig(code.trim());
        if (BUILT_IN_YES.equals(entity.getBuiltIn())) {
            throw new CustomException("系统内置参数禁止删除");
        }

        entity.setDeleted(GlobalConst.YESI);
        entity.setUpdateUser(getCurrentAccountCode());
        entity.setUpdateTime(LocalDateTime.now());
        sysConfigEntityRepository.save(entity);
        log.info("删除系统参数成功，code: {}, configKey: {}", entity.getCode(), entity.getConfigKey());
    }

    /**
     * 按参数键名查询系统参数并启用缓存。
     *
     * @param configKey 参数键名
     * @return 系统参数信息
     */
    @Cacheable(cacheNames = CacheConfiguration.CACHE_SYS_CONFIG, key = "#configKey")
    public SysConfigVO getByKey(String configKey) {
        if (StringUtils.isBlank(configKey)) {
            throw new CustomException("参数键名不能为空");
        }
        SysConfigEntity entity = sysConfigEntityRepository
                .findByConfigKeyAndDeleted(configKey.trim(), GlobalConst.NOT)
                .orElseThrow(() -> new CustomException("系统参数不存在或已删除"));
        return new SysConfigVO(entity);
    }

    /**
     * 安全读取字符串类型系统参数（优先读 {@code sysConfig} 缓存，未命中时查库并回填缓存；
     * 查不到或发生异常时返回默认值，绝不阻断业务主流程）。
     *
     * @param configKey    参数键名
     * @param defaultValue 默认值
     * @return 参数值或默认值
     */
    public String getStringValue(String configKey, String defaultValue) {
        if (StringUtils.isBlank(configKey)) {
            return defaultValue;
        }
        String normalizedKey = configKey.trim();
        try {
            Cache cache = cacheManager != null ? cacheManager.getCache(CacheConfiguration.CACHE_SYS_CONFIG) : null;
            if (cache != null) {
                SysConfigVO cached = cache.get(normalizedKey, SysConfigVO.class);
                if (cached != null) {
                    return cached.getConfigValue() != null ? cached.getConfigValue() : defaultValue;
                }
            }
            if (sysConfigEntityRepository == null) {
                return defaultValue;
            }
            Optional<SysConfigEntity> entityOptional = sysConfigEntityRepository
                    .findByConfigKeyAndDeleted(normalizedKey, GlobalConst.NOT);
            if (entityOptional.isEmpty()) {
                return defaultValue;
            }
            SysConfigEntity entity = entityOptional.get();
            if (cache != null) {
                cache.put(normalizedKey, new SysConfigVO(entity));
            }
            return entity.getConfigValue() != null ? entity.getConfigValue() : defaultValue;
        } catch (Exception ex) {
            log.warn("读取系统参数失败，将使用默认值，configKey: {}", normalizedKey, ex);
            return defaultValue;
        }
    }

    /**
     * 安全读取布尔类型系统参数，查不到或格式非法时返回默认值。
     *
     * @param configKey    参数键名
     * @param defaultValue 默认值
     * @return 参数布尔值
     */
    public boolean getBooleanValue(String configKey, boolean defaultValue) {
        String raw = getStringValue(configKey, null);
        if (StringUtils.isBlank(raw)) {
            return defaultValue;
        }
        String normalized = raw.trim().toLowerCase(Locale.ROOT);
        if ("true".equals(normalized) || "1".equals(normalized) || "yes".equals(normalized)
                || "y".equals(normalized) || "on".equals(normalized)) {
            return true;
        }
        if ("false".equals(normalized) || "0".equals(normalized) || "no".equals(normalized)
                || "n".equals(normalized) || "off".equals(normalized)) {
            return false;
        }
        log.warn("系统参数布尔值格式非法，将使用默认值，configKey: {}, configValue: {}", configKey, raw);
        return defaultValue;
    }

    /**
     * 安全读取整数类型系统参数并钳位在 {@code [min, max]} 区间内，查不到或格式非法时返回默认值。
     *
     * @param configKey    参数键名
     * @param defaultValue 默认值
     * @param min          允许最小值
     * @param max          允许最大值
     * @return 合法区间内的整数值
     */
    public int getIntValue(String configKey, int defaultValue, int min, int max) {
        int lower = Math.min(min, max);
        int upper = Math.max(min, max);
        int safeDefault = Math.max(lower, Math.min(upper, defaultValue));
        String raw = getStringValue(configKey, null);
        if (StringUtils.isBlank(raw)) {
            return safeDefault;
        }
        try {
            int parsed = Integer.parseInt(raw.trim());
            return Math.max(lower, Math.min(upper, parsed));
        } catch (NumberFormatException ex) {
            log.warn("系统参数整数格式非法，将使用默认值，configKey: {}, configValue: {}", configKey, raw);
            return safeDefault;
        }
    }

    /**
     * 读取登录会话超时时间（毫秒），优先取系统参数 {@code sys.session.timeoutMinutes}，
     * 未配置或异常时按 {@code defaultTimeoutMillis} 兜底。
     *
     * @param defaultTimeoutMillis 兜底默认超时毫秒数
     * @return 合法区间内的会话超时毫秒数（最少 1 分钟）
     */
    public long getSessionTimeoutMillis(long defaultTimeoutMillis) {
        int defaultMinutes = (int) Math.max(
                MIN_SESSION_TIMEOUT_MINUTES,
                Math.min(MAX_SESSION_TIMEOUT_MINUTES, Math.max(defaultTimeoutMillis, 60_000L) / 60_000L)
        );
        int minutes = getIntValue(
                KEY_SESSION_TIMEOUT_MINUTES,
                defaultMinutes,
                MIN_SESSION_TIMEOUT_MINUTES,
                MAX_SESSION_TIMEOUT_MINUTES
        );
        return minutes * 60_000L;
    }

    /**
     * 校验参数键值格式与关键内置参数值域，并返回规范化后的存储值。
     */
    private String validateAndNormalizeConfigValue(String configKey, String configValue, SysConfigTypeEnum typeEnum) {
        String trimmed = configValue.trim();
        if (typeEnum == SysConfigTypeEnum.NUMBER) {
            try {
                double parsed = Double.parseDouble(trimmed);
                if (!Double.isFinite(parsed)) {
                    throw new CustomException("数字类型参数请输入合法数值");
                }
            } catch (NumberFormatException ex) {
                throw new CustomException("数字类型参数请输入合法数值");
            }
            validateBuiltinIntRange(configKey, trimmed);
            return trimmed;
        }
        if (typeEnum == SysConfigTypeEnum.BOOLEAN) {
            String lower = trimmed.toLowerCase(Locale.ROOT);
            if (!"true".equals(lower) && !"false".equals(lower)) {
                throw new CustomException("布尔类型参数仅支持 true 或 false");
            }
            return lower;
        }
        if (typeEnum == SysConfigTypeEnum.JSON) {
            if (StringUtils.isBlank(trimmed)) {
                throw new CustomException("JSON 类型参数请输入合法的 JSON 格式");
            }
            try {
                JSON_VALIDATOR.readTree(trimmed);
            } catch (Exception ex) {
                throw new CustomException("JSON 类型参数请输入合法的 JSON 格式");
            }
            return trimmed;
        }
        return configValue;
    }

    private void validateBuiltinIntRange(String configKey, String rawNumber) {
        if (KEY_SESSION_TIMEOUT_MINUTES.equals(configKey)) {
            assertIntRange(rawNumber, MIN_SESSION_TIMEOUT_MINUTES, MAX_SESSION_TIMEOUT_MINUTES, "会话超时时间（分钟）");
        } else if (KEY_LOGIN_FAIL_MAX_ATTEMPTS.equals(configKey)) {
            assertIntRange(rawNumber, MIN_LOGIN_FAIL_ATTEMPTS, MAX_LOGIN_FAIL_ATTEMPTS, "登录失败最大尝试次数");
        } else if (KEY_LOGIN_FAIL_LOCK_MINUTES.equals(configKey)) {
            assertIntRange(rawNumber, MIN_LOGIN_FAIL_LOCK_MINUTES, MAX_LOGIN_FAIL_LOCK_MINUTES, "登录失败锁定时长（分钟）");
        } else if (KEY_PASSWORD_MIN_LENGTH.equals(configKey)) {
            assertIntRange(rawNumber, 6, 32, "密码最小长度");
        }
    }

    private void assertIntRange(String rawNumber, int min, int max, String label) {
        int value;
        try {
            value = Integer.parseInt(rawNumber);
        } catch (NumberFormatException ex) {
            throw new CustomException(label + "必须为整数");
        }
        if (value < min || value > max) {
            throw new CustomException(label + "必须在 " + min + " 到 " + max + " 之间");
        }
    }

    /**
     * 查询未删除的系统参数实体，不存在时抛出业务异常。
     */
    private SysConfigEntity getUndeletedConfig(String code) {
        return sysConfigEntityRepository.findByCodeAndDeleted(code, GlobalConst.NOT)
                .orElseThrow(() -> new CustomException("系统参数不存在或已删除"));
    }

    /**
     * 校验字符串长度上限。
     */
    private void validateLength(String value, int maxLength, String errorMessage) {
        if (value != null && value.length() > maxLength) {
            throw new CustomException(errorMessage);
        }
    }

    /**
     * 校验并规范化内置标识（仅允许 0 或 1）。
     */
    private Integer normalizeBuiltIn(Integer builtIn, Integer defaultValue) {
        if (builtIn == null) {
            return defaultValue;
        }
        if (!BUILT_IN_YES.equals(builtIn) && !BUILT_IN_NO.equals(builtIn)) {
            throw new CustomException("非法的内置标识值，仅支持 0（否）或 1（是）");
        }
        return builtIn;
    }

    /**
     * 获取当前登录账号编码。
     */
    private String getCurrentAccountCode() {
        AccountEntity currentAccount = AppThreadLocal.getInstance().getCurrentAccount();
        return currentAccount != null ? currentAccount.getCode() : null;
    }
}
