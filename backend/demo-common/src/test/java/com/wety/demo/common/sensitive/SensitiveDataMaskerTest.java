package com.wety.demo.common.sensitive;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@link SensitiveDataMasker} 与 {@link SensitiveJsonSerializer} 单元测试。
 */
class SensitiveDataMaskerTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @AfterEach
    void tearDown() {
        SensitiveContext.clear();
    }

    @Test
    void mask_shouldHandleAllSensitiveTypesSafely() {
        assertEquals("138****1234", SensitiveDataMasker.mask("13800131234", SensitiveType.PHONE));
        assertEquals("w***@163.com", SensitiveDataMasker.mask("wety@163.com", SensitiveType.EMAIL));
        assertEquals("*@163.com", SensitiveDataMasker.mask("a@163.com", SensitiveType.EMAIL));
        assertEquals("110***********1234", SensitiveDataMasker.mask("110101199001011234", SensitiveType.ID_CARD));
        assertEquals("张*", SensitiveDataMasker.mask("张三", SensitiveType.NAME));
        assertEquals("张*丰", SensitiveDataMasker.mask("张三丰", SensitiveType.NAME));
        assertEquals("******", SensitiveDataMasker.mask("secret", SensitiveType.PASSWORD));
        assertEquals("", SensitiveDataMasker.mask("", SensitiveType.PHONE));
    }

    @Test
    void jacksonSerialization_shouldMaskByDefaultAndSkipWhenContextEnabled() throws Exception {
        SampleVo vo = new SampleVo();
        vo.setPhone("13912345678");
        vo.setEmail("tester@example.com");
        vo.setNormal("plain");

        String maskedJson = objectMapper.writeValueAsString(vo);
        assertTrue(maskedJson.contains("139****5678"));
        assertTrue(maskedJson.contains("t***@example.com"));
        assertTrue(maskedJson.contains("plain"));

        SensitiveContext.setSkipMasking(true);
        String rawJson = objectMapper.writeValueAsString(vo);
        assertTrue(rawJson.contains("13912345678"));
        assertTrue(rawJson.contains("tester@example.com"));
        assertFalse(rawJson.contains("139****5678"));
    }

    static class SampleVo {

        @Sensitive(type = SensitiveType.PHONE)
        private String phone;

        @Sensitive(type = SensitiveType.EMAIL)
        private String email;

        private String normal;

        public String getPhone() {
            return phone;
        }

        public void setPhone(String phone) {
            this.phone = phone;
        }

        public String getEmail() {
            return email;
        }

        public void setEmail(String email) {
            this.email = email;
        }

        public String getNormal() {
            return normal;
        }

        public void setNormal(String normal) {
            this.normal = normal;
        }
    }
}
