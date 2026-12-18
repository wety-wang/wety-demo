package com.wety.demo.core.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.exc.InvalidTypeIdException;
import com.wety.demo.common.entity.AccountEntity;
import com.wety.demo.module.organization.vo.DeptTreeVO;
import com.wety.demo.module.user.support.AuthenticationCheckerImpl;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@link RedisCacheConfig} Jackson 类型白名单反序列化安全单元测试。
 */
class RedisCacheConfigTest {

    @Test
    void whitelistedObjectMapper_shouldSerializeAndDeserializeDomainObjectsAndCollections() throws Exception {
        ObjectMapper mapper = RedisCacheConfig.createWhitelistedRedisObjectMapper();

        AccountEntity account = new AccountEntity();
        account.setCode("acc-1");
        account.setLoginName("alice");
        AuthenticationCheckerImpl.CachedAuthSession session =
                new AuthenticationCheckerImpl.CachedAuthSession(account, "tok-1", 123456L);

        String sessionJson = mapper.writeValueAsString(session);
        AuthenticationCheckerImpl.CachedAuthSession restoredSession =
                mapper.readValue(sessionJson, AuthenticationCheckerImpl.CachedAuthSession.class);
        assertEquals("acc-1", restoredSession.getAccount().getCode());
        assertEquals("tok-1", restoredSession.getToken());

        DeptTreeVO dept = new DeptTreeVO();
        dept.setCode("dept-1");
        dept.setName("研发部");
        List<DeptTreeVO> list = new ArrayList<>(List.of(dept));
        String listJson = mapper.writeValueAsString(list);
        Object restoredList = mapper.readValue(listJson, Object.class);
        assertTrue(restoredList instanceof List<?>);
    }

    @Test
    void whitelistedObjectMapper_shouldRejectUntrustedGadgetTypes() {
        ObjectMapper mapper = RedisCacheConfig.createWhitelistedRedisObjectMapper();
        String maliciousJson = "{\"@class\":\"javax.script.SimpleScriptContext\"}";

        assertThrows(InvalidTypeIdException.class, () -> mapper.readValue(maliciousJson, Object.class));
    }
}
