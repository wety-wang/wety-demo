package com.wety.demo.common.util;

import java.security.SecureRandom;

/**
 * 业务唯一标识与安全凭据生成器。
 *
 * <p>默认生成 16 位 URL 安全 Base62 短唯一字符串（约 95-bit 熵），
 * 同时提供 32 位高熵安全凭据生成方法专供会话 Token 与验证码标识使用。</p>
 *
 * @author wety
 */
public class UUIDGenerator {

    /** 默认业务短 ID 长度。 */
    public static final int DEFAULT_SHORT_ID_LENGTH = 16;

    /** 最小允许的短 ID 长度。 */
    public static final int MIN_SHORT_ID_LENGTH = 8;

    /** 安全随机凭据默认长度（32 位 Base62 约 190-bit 熵，满足 128-bit+ 安全要求）。 */
    public static final int SECURE_TOKEN_LENGTH = 32;

    /** Base62 字符集（0-9A-Za-z），URL 与文件名安全。 */
    private static final char[] BASE62_CHARS =
            "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz".toCharArray();

    /** 密码学安全伪随机数生成器（线程安全）。 */
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private UUIDGenerator() {
    }

    /**
     * 生成默认 16 位 URL 安全 Base62 短唯一字符串（兼容历史调用签名）。
     *
     * @return 16 位 Base62 唯一字符串
     */
    public static String generatorUUID() {
        return generateShortId();
    }

    /**
     * 生成默认 16 位 URL 安全 Base62 短唯一字符串。
     *
     * @return 16 位 Base62 唯一字符串
     */
    public static String generateShortId() {
        return generateShortId(DEFAULT_SHORT_ID_LENGTH);
    }

    /**
     * 生成指定长度的 URL 安全 Base62 短唯一字符串。
     *
     * @param length 目标长度（不得小于 {@value #MIN_SHORT_ID_LENGTH}）
     * @return 指定长度的 Base62 唯一字符串
     * @throws IllegalArgumentException 长度小于 {@value #MIN_SHORT_ID_LENGTH} 时抛出
     */
    public static String generateShortId(int length) {
        if (length < MIN_SHORT_ID_LENGTH) {
            throw new IllegalArgumentException("短唯一标识长度不能小于 " + MIN_SHORT_ID_LENGTH);
        }
        return generateRandomBase62(length);
    }

    /**
     * 生成 32 位高熵安全随机凭据，专供登录会话 Token 与图形验证码标识使用。
     *
     * @return 32 位 Base62 安全随机字符串
     */
    public static String generateSecureToken() {
        return generateRandomBase62(SECURE_TOKEN_LENGTH);
    }

    private static String generateRandomBase62(int length) {
        char[] buffer = new char[length];
        for (int i = 0; i < length; i++) {
            buffer[i] = BASE62_CHARS[SECURE_RANDOM.nextInt(BASE62_CHARS.length)];
        }
        return new String(buffer);
    }
}
