package com.wety.demo.module.system.service;

import com.wety.demo.common.constant.GlobalConst;
import com.wety.demo.common.entity.AccountEntity;
import com.wety.demo.common.entity.SysConfigEntity;
import com.wety.demo.common.entity.SysConfigEntityRepository;
import com.wety.demo.common.exception.CustomException;
import com.wety.demo.core.config.CacheConfiguration;
import com.wety.demo.core.misc.AppThreadLocal;
import com.wety.demo.module.system.dto.SysConfigAddDTO;
import com.wety.demo.module.system.dto.SysConfigPageQueryDTO;
import com.wety.demo.module.system.dto.SysConfigUpdateDTO;
import com.wety.demo.module.system.vo.SysConfigVO;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.cache.CacheManager;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;
import com.wety.demo.common.response.PageResult;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@link SysConfigService} 单元测试。
 */
@ExtendWith(MockitoExtension.class)
class SysConfigServiceTest {

    @Mock
    private SysConfigEntityRepository sysConfigEntityRepository;

    @Spy
    private CacheManager cacheManager = new ConcurrentMapCacheManager(CacheConfiguration.CACHE_SYS_CONFIG);

    @InjectMocks
    private SysConfigService sysConfigService;

    @BeforeEach
    void setUp() {
        cacheManager.getCache(CacheConfiguration.CACHE_SYS_CONFIG).clear();
        AccountEntity operator = new AccountEntity();
        operator.setCode("acc-admin");
        AppThreadLocal.getInstance().putCurrentAccount(operator);
    }

    @AfterEach
    void tearDown() {
        AppThreadLocal.getInstance().removeBinding();
    }

    @Test
    void listPageable_shouldForceDeletedNotAndReturnPage() {
        SysConfigEntity entity = buildConfig("cfg-1", "sys.site.name", "系统名称", "Wety Admin", "STRING", 1);
        when(sysConfigEntityRepository.findAll(any(SysConfigPageQueryDTO.class), any(Pageable.class)))
                .thenReturn(new PageImpl<>(Collections.singletonList(entity)));

        SysConfigPageQueryDTO queryDTO = new SysConfigPageQueryDTO();
        queryDTO.setPageNumber(1);
        queryDTO.setPageSize(10);
        queryDTO.setConfigKey(" sys.site ");
        queryDTO.setDeleted(GlobalConst.YESI);

        PageResult<SysConfigVO> result = sysConfigService.listPageable(queryDTO);

        assertEquals(GlobalConst.NOT, queryDTO.getDeleted());
        assertEquals("sys.site", queryDTO.getConfigKey());
        assertEquals(1, result.getTotalElements());
        assertEquals("Wety Admin", result.getContent().get(0).getConfigValue());
    }

    @Test
    void listPageable_shouldRejectInvalidSortColumn() {
        SysConfigPageQueryDTO queryDTO = new SysConfigPageQueryDTO();
        queryDTO.setPageNumber(1);
        queryDTO.setPageSize(10);
        queryDTO.setColumn("configValue");
        queryDTO.setOrder("desc");

        CustomException ex = assertThrows(CustomException.class, () -> sysConfigService.listPageable(queryDTO));
        assertTrue(ex.getMessage().contains("不支持按字段"));
    }

    @Test
    void add_shouldSaveWithDefaultTypeAndBuiltIn() {
        when(sysConfigEntityRepository.existsByConfigKeyAndDeleted("app.theme", GlobalConst.NOT))
                .thenReturn(false);

        SysConfigAddDTO addDTO = new SysConfigAddDTO();
        addDTO.setConfigKey(" app.theme ");
        addDTO.setConfigName(" 默认主题 ");
        addDTO.setConfigValue("dark");

        sysConfigService.add(addDTO);

        ArgumentCaptor<SysConfigEntity> captor = ArgumentCaptor.forClass(SysConfigEntity.class);
        verify(sysConfigEntityRepository).save(captor.capture());
        SysConfigEntity saved = captor.getValue();
        assertNotNull(saved.getCode());
        assertEquals("app.theme", saved.getConfigKey());
        assertEquals("默认主题", saved.getConfigName());
        assertEquals("dark", saved.getConfigValue());
        assertEquals("STRING", saved.getConfigType());
        assertEquals(GlobalConst.NOT, saved.getBuiltIn());
        assertEquals(GlobalConst.NOT, saved.getDeleted());
        assertEquals("acc-admin", saved.getCreateUser());
    }

    @Test
    void add_shouldRejectDuplicateConfigKey() {
        when(sysConfigEntityRepository.existsByConfigKeyAndDeleted("sys.site.name", GlobalConst.NOT))
                .thenReturn(true);

        SysConfigAddDTO addDTO = new SysConfigAddDTO();
        addDTO.setConfigKey("sys.site.name");
        addDTO.setConfigName("系统名称");
        addDTO.setConfigValue("Demo");

        CustomException ex = assertThrows(CustomException.class, () -> sysConfigService.add(addDTO));
        assertTrue(ex.getMessage().contains("已存在"));
    }

    @Test
    void add_shouldRejectUnsupportedConfigType() {
        when(sysConfigEntityRepository.existsByConfigKeyAndDeleted("app.custom", GlobalConst.NOT))
                .thenReturn(false);

        SysConfigAddDTO addDTO = new SysConfigAddDTO();
        addDTO.setConfigKey("app.custom");
        addDTO.setConfigName("自定义");
        addDTO.setConfigValue("x");
        addDTO.setConfigType("YAML");

        CustomException ex = assertThrows(CustomException.class, () -> sysConfigService.add(addDTO));
        assertTrue(ex.getMessage().contains("不支持的参数类型"));
    }

    @Test
    void update_shouldUpdateValidConfig() {
        SysConfigEntity existing = buildConfig("cfg-1", "app.pageSize", "默认分页", "10", "NUMBER", 0);
        when(sysConfigEntityRepository.findByCodeAndDeleted("cfg-1", GlobalConst.NOT))
                .thenReturn(Optional.of(existing));
        when(sysConfigEntityRepository.existsByConfigKeyAndDeletedAndCodeNot(
                "app.pageSize", GlobalConst.NOT, "cfg-1")).thenReturn(false);

        SysConfigUpdateDTO updateDTO = new SysConfigUpdateDTO();
        updateDTO.setCode("cfg-1");
        updateDTO.setConfigKey("app.pageSize");
        updateDTO.setConfigName("默认每页条数");
        updateDTO.setConfigValue("20");
        updateDTO.setConfigType("number");

        sysConfigService.update(updateDTO);

        assertEquals("默认每页条数", existing.getConfigName());
        assertEquals("20", existing.getConfigValue());
        assertEquals("NUMBER", existing.getConfigType());
        verify(sysConfigEntityRepository).save(existing);
    }

    @Test
    void update_shouldRejectDuplicateConfigKey() {
        SysConfigEntity existing = buildConfig("cfg-1", "app.a", "参数A", "1", "STRING", 0);
        when(sysConfigEntityRepository.findByCodeAndDeleted("cfg-1", GlobalConst.NOT))
                .thenReturn(Optional.of(existing));
        when(sysConfigEntityRepository.existsByConfigKeyAndDeletedAndCodeNot(
                "sys.site.name", GlobalConst.NOT, "cfg-1")).thenReturn(true);

        SysConfigUpdateDTO updateDTO = new SysConfigUpdateDTO();
        updateDTO.setCode("cfg-1");
        updateDTO.setConfigKey("sys.site.name");
        updateDTO.setConfigName("参数A");
        updateDTO.setConfigValue("1");

        CustomException ex = assertThrows(CustomException.class, () -> sysConfigService.update(updateDTO));
        assertTrue(ex.getMessage().contains("已存在"));
    }

    @Test
    void update_shouldRejectClearingBuiltInFlagOnBuiltInConfig() {
        SysConfigEntity builtIn = buildConfig("cfg-1", "sys.site.name", "系统名称", "Wety Admin", "STRING", 1);
        when(sysConfigEntityRepository.findByCodeAndDeleted("cfg-1", GlobalConst.NOT))
                .thenReturn(Optional.of(builtIn));
        when(sysConfigEntityRepository.existsByConfigKeyAndDeletedAndCodeNot(
                "sys.site.name", GlobalConst.NOT, "cfg-1")).thenReturn(false);

        SysConfigUpdateDTO updateDTO = new SysConfigUpdateDTO();
        updateDTO.setCode("cfg-1");
        updateDTO.setConfigKey("sys.site.name");
        updateDTO.setConfigName("系统名称");
        updateDTO.setConfigValue("Wety Admin");
        updateDTO.setBuiltIn(0);

        CustomException ex = assertThrows(CustomException.class, () -> sysConfigService.update(updateDTO));
        assertTrue(ex.getMessage().contains("系统内置参数不允许取消内置标识"));
    }

    @Test
    void delete_shouldRejectBuiltInConfig() {
        SysConfigEntity builtIn = buildConfig("cfg-1", "sys.site.name", "系统名称", "Wety Admin", "STRING", 1);
        when(sysConfigEntityRepository.findByCodeAndDeleted("cfg-1", GlobalConst.NOT))
                .thenReturn(Optional.of(builtIn));

        CustomException ex = assertThrows(CustomException.class, () -> sysConfigService.delete("cfg-1"));
        assertTrue(ex.getMessage().contains("内置参数禁止删除"));
    }

    @Test
    void delete_shouldSoftDeleteCustomConfig() {
        SysConfigEntity custom = buildConfig("cfg-2", "app.custom", "自定义参数", "abc", "STRING", 0);
        when(sysConfigEntityRepository.findByCodeAndDeleted("cfg-2", GlobalConst.NOT))
                .thenReturn(Optional.of(custom));

        sysConfigService.delete("cfg-2");

        assertEquals(GlobalConst.YESI, custom.getDeleted());
        verify(sysConfigEntityRepository).save(custom);
    }

    @Test
    void getByKey_shouldReturnSysConfigVO() {
        SysConfigEntity entity = buildConfig("cfg-1", "sys.site.name", "系统名称", "Wety Admin", "STRING", 1);
        when(sysConfigEntityRepository.findByConfigKeyAndDeleted("sys.site.name", GlobalConst.NOT))
                .thenReturn(Optional.of(entity));

        SysConfigVO result = sysConfigService.getByKey(" sys.site.name ");

        assertEquals("cfg-1", result.getCode());
        assertEquals("sys.site.name", result.getConfigKey());
        assertEquals("Wety Admin", result.getConfigValue());
        assertEquals("STRING", result.getConfigType());
        assertEquals(1, result.getBuiltIn());
    }

    @Test
    void getByKey_shouldThrowWhenNotFound() {
        when(sysConfigEntityRepository.findByConfigKeyAndDeleted("unknown.key", GlobalConst.NOT))
                .thenReturn(Optional.empty());

        CustomException ex = assertThrows(CustomException.class, () -> sysConfigService.getByKey("unknown.key"));
        assertTrue(ex.getMessage().contains("不存在"));
    }

    @Test
    void getTypedValues_shouldUseCacheAndFallbackSafely() {
        SysConfigEntity siteName = buildConfig("cfg-1", "sys.site.name", "系统名称", "Custom Portal", "STRING", 1);
        SysConfigEntity captcha = buildConfig("cfg-2", "sys.login.captcha.enabled", "验证码开关", "false", "BOOLEAN", 1);
        SysConfigEntity pwdMin = buildConfig("cfg-3", "sys.password.minLength", "密码最小长度", "10", "NUMBER", 1);

        when(sysConfigEntityRepository.findByConfigKeyAndDeleted("sys.site.name", GlobalConst.NOT))
                .thenReturn(Optional.of(siteName));
        when(sysConfigEntityRepository.findByConfigKeyAndDeleted("sys.login.captcha.enabled", GlobalConst.NOT))
                .thenReturn(Optional.of(captcha));
        when(sysConfigEntityRepository.findByConfigKeyAndDeleted("sys.password.minLength", GlobalConst.NOT))
                .thenReturn(Optional.of(pwdMin));
        when(sysConfigEntityRepository.findByConfigKeyAndDeleted("missing.key", GlobalConst.NOT))
                .thenReturn(Optional.empty());
        when(sysConfigEntityRepository.findByConfigKeyAndDeleted("error.key", GlobalConst.NOT))
                .thenThrow(new RuntimeException("DB unavailable"));

        // 首次读库并回填缓存，二次读取走缓存不重复查库
        assertEquals("Custom Portal", sysConfigService.getStringValue("sys.site.name", "Wety Admin"));
        assertEquals("Custom Portal", sysConfigService.getStringValue("sys.site.name", "Wety Admin"));
        verify(sysConfigEntityRepository, times(1)).findByConfigKeyAndDeleted("sys.site.name", GlobalConst.NOT);

        assertFalse(sysConfigService.getBooleanValue("sys.login.captcha.enabled", true));
        assertEquals(10, sysConfigService.getIntValue("sys.password.minLength", 6, 6, 32));

        // 缺失与异常时返回默认值且不抛出异常
        assertEquals("Default", sysConfigService.getStringValue("missing.key", "Default"));
        assertTrue(sysConfigService.getBooleanValue("error.key", true));
        assertEquals(6, sysConfigService.getIntValue("error.key", 6, 6, 32));

        // 整数越界时自动钳位到 [min, max]
        SysConfigEntity tooSmall = buildConfig("cfg-4", "num.small", "过小", "2", "NUMBER", 0);
        when(sysConfigEntityRepository.findByConfigKeyAndDeleted("num.small", GlobalConst.NOT))
                .thenReturn(Optional.of(tooSmall));
        assertEquals(6, sysConfigService.getIntValue("num.small", 6, 6, 32));
    }

    @Test
    void addAndUpdate_shouldValidateTypeFormatAndBuiltinIntRanges() {
        when(sysConfigEntityRepository.existsByConfigKeyAndDeleted(any(String.class), any(Integer.class)))
                .thenReturn(false);

        SysConfigAddDTO badNumber = new SysConfigAddDTO();
        badNumber.setConfigKey("app.num");
        badNumber.setConfigName("数字参数");
        badNumber.setConfigType("NUMBER");
        badNumber.setConfigValue("not-a-number");
        assertThrows(CustomException.class, () -> sysConfigService.add(badNumber));

        SysConfigAddDTO badBoolean = new SysConfigAddDTO();
        badBoolean.setConfigKey("app.bool");
        badBoolean.setConfigName("布尔参数");
        badBoolean.setConfigType("BOOLEAN");
        badBoolean.setConfigValue("yes");
        assertThrows(CustomException.class, () -> sysConfigService.add(badBoolean));

        SysConfigAddDTO validBoolean = new SysConfigAddDTO();
        validBoolean.setConfigKey("app.bool.ok");
        validBoolean.setConfigName("布尔参数");
        validBoolean.setConfigType("BOOLEAN");
        validBoolean.setConfigValue(" TRUE ");
        sysConfigService.add(validBoolean);
        ArgumentCaptor<SysConfigEntity> boolCaptor = ArgumentCaptor.forClass(SysConfigEntity.class);
        verify(sysConfigEntityRepository, times(1)).save(boolCaptor.capture());
        assertEquals("true", boolCaptor.getValue().getConfigValue());

        SysConfigAddDTO badJson = new SysConfigAddDTO();
        badJson.setConfigKey("app.json");
        badJson.setConfigName("JSON参数");
        badJson.setConfigType("JSON");
        badJson.setConfigValue("{bad");
        assertThrows(CustomException.class, () -> sysConfigService.add(badJson));

        SysConfigEntity timeoutCfg = buildConfig(
                "cfg-timeout",
                SysConfigService.KEY_SESSION_TIMEOUT_MINUTES,
                "会话超时时间（分钟）",
                "30",
                "NUMBER",
                1
        );
        when(sysConfigEntityRepository.findByCodeAndDeleted("cfg-timeout", GlobalConst.NOT))
                .thenReturn(Optional.of(timeoutCfg));
        when(sysConfigEntityRepository.existsByConfigKeyAndDeletedAndCodeNot(
                SysConfigService.KEY_SESSION_TIMEOUT_MINUTES, GlobalConst.NOT, "cfg-timeout"))
                .thenReturn(false);

        SysConfigUpdateDTO outOfRangeTimeout = new SysConfigUpdateDTO();
        outOfRangeTimeout.setCode("cfg-timeout");
        outOfRangeTimeout.setConfigKey(SysConfigService.KEY_SESSION_TIMEOUT_MINUTES);
        outOfRangeTimeout.setConfigName("会话超时时间（分钟）");
        outOfRangeTimeout.setConfigValue("0");
        assertThrows(CustomException.class, () -> sysConfigService.update(outOfRangeTimeout));

        SysConfigUpdateDTO validTimeout = new SysConfigUpdateDTO();
        validTimeout.setCode("cfg-timeout");
        validTimeout.setConfigKey(SysConfigService.KEY_SESSION_TIMEOUT_MINUTES);
        validTimeout.setConfigName("会话超时时间（分钟）");
        validTimeout.setConfigValue(" 45 ");
        sysConfigService.update(validTimeout);
        assertEquals("45", timeoutCfg.getConfigValue());
    }

    @Test
    void getSessionTimeoutMillis_shouldReadMinutesAndFallbackSafely() {
        SysConfigEntity timeoutCfg = buildConfig(
                "cfg-timeout",
                SysConfigService.KEY_SESSION_TIMEOUT_MINUTES,
                "会话超时时间（分钟）",
                "45",
                "NUMBER",
                1
        );
        when(sysConfigEntityRepository.findByConfigKeyAndDeleted(
                SysConfigService.KEY_SESSION_TIMEOUT_MINUTES, GlobalConst.NOT))
                .thenReturn(Optional.of(timeoutCfg));

        assertEquals(45 * 60_000L, sysConfigService.getSessionTimeoutMillis(1_800_000L));

        cacheManager.getCache(CacheConfiguration.CACHE_SYS_CONFIG).clear();
        when(sysConfigEntityRepository.findByConfigKeyAndDeleted(
                SysConfigService.KEY_SESSION_TIMEOUT_MINUTES, GlobalConst.NOT))
                .thenReturn(Optional.empty());
        assertEquals(1_800_000L, sysConfigService.getSessionTimeoutMillis(1_800_000L));
    }

    private SysConfigEntity buildConfig(String code,
                                        String key,
                                        String name,
                                        String value,
                                        String type,
                                        Integer builtIn) {
        SysConfigEntity entity = new SysConfigEntity();
        entity.setId(1L);
        entity.setCode(code);
        entity.setConfigKey(key);
        entity.setConfigName(name);
        entity.setConfigValue(value);
        entity.setConfigType(type);
        entity.setBuiltIn(builtIn);
        entity.setDeleted(GlobalConst.NOT);
        entity.setCreateTime(LocalDateTime.now());
        entity.setUpdateTime(LocalDateTime.now());
        return entity;
    }
}
