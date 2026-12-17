package com.wety.demo.common.util;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@link UUIDGenerator} 单元测试。
 */
class UUIDGeneratorTest {

    private static final Pattern BASE62_16_PATTERN = Pattern.compile("^[0-9A-Za-z]{16}$");
    private static final Pattern BASE62_32_PATTERN = Pattern.compile("^[0-9A-Za-z]{32}$");

    @Test
    void generatorUUIDAndGenerateShortId_shouldReturn16CharUrlSafeBase62() {
        String legacyAlias = UUIDGenerator.generatorUUID();
        String shortId = UUIDGenerator.generateShortId();

        assertNotNull(legacyAlias);
        assertNotNull(shortId);
        assertTrue(BASE62_16_PATTERN.matcher(legacyAlias).matches());
        assertTrue(BASE62_16_PATTERN.matcher(shortId).matches());
    }

    @Test
    void generateShortId_shouldSupportCustomLengthAndRejectTooShort() {
        String id8 = UUIDGenerator.generateShortId(8);
        String id24 = UUIDGenerator.generateShortId(24);

        assertEquals(8, id8.length());
        assertEquals(24, id24.length());
        assertTrue(id8.matches("^[0-9A-Za-z]{8}$"));
        assertTrue(id24.matches("^[0-9A-Za-z]{24}$"));

        assertThrows(IllegalArgumentException.class, () -> UUIDGenerator.generateShortId(7));
        assertThrows(IllegalArgumentException.class, () -> UUIDGenerator.generateShortId(0));
    }

    @Test
    void generateShortId_shouldHaveNoCollisionsAcross10000Calls() {
        int count = 10_000;
        Set<String> generated = new HashSet<>(count);
        for (int i = 0; i < count; i++) {
            String id = UUIDGenerator.generateShortId();
            assertTrue(BASE62_16_PATTERN.matcher(id).matches());
            assertTrue(generated.add(id), "第 " + i + " 次生成发生碰撞: " + id);
        }
        assertEquals(count, generated.size());
    }

    @Test
    void generateSecureToken_shouldReturn32CharHighEntropyToken() {
        int count = 1_000;
        Set<String> tokens = new HashSet<>(count);
        for (int i = 0; i < count; i++) {
            String token = UUIDGenerator.generateSecureToken();
            assertNotNull(token);
            assertTrue(BASE62_32_PATTERN.matcher(token).matches());
            assertTrue(tokens.add(token));
        }
        assertEquals(count, tokens.size());
    }
}
