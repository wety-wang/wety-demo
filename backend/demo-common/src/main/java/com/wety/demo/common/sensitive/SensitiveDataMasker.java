package com.wety.demo.common.sensitive;

import org.apache.commons.lang3.StringUtils;

/**
 * 敏感数据掩码工具。
 *
 * @author wety
 */
public final class SensitiveDataMasker {

    private SensitiveDataMasker() {
    }

    /**
     * 按脱敏策略对原始文本执行掩码处理。
     *
     * @param raw  原始文本
     * @param type 脱敏策略
     * @return 脱敏后文本；空串或 null 原样返回
     */
    public static String mask(String raw, SensitiveType type) {
        if (StringUtils.isBlank(raw) || type == null) {
            return raw;
        }
        String value = raw.trim();
        return switch (type) {
            case PHONE -> maskKeepEnds(value, 3, 4);
            case EMAIL -> maskEmail(value);
            case ID_CARD -> maskKeepEnds(value, 3, 4);
            case NAME -> maskName(value);
            case BANK_CARD -> maskKeepEnds(value, 4, 4);
            case FIXED_PHONE -> maskKeepEnds(value, 4, 2);
            case PASSWORD -> "******";
        };
    }

    private static String maskEmail(String email) {
        int atIndex = email.indexOf('@');
        if (atIndex <= 0) {
            return maskKeepEnds(email, 1, 1);
        }
        String prefix = email.substring(0, atIndex);
        String domain = email.substring(atIndex);
        if (prefix.length() == 1) {
            return "*" + domain;
        }
        return prefix.charAt(0) + "***" + domain;
    }

    private static String maskName(String name) {
        int len = name.length();
        if (len == 1) {
            return "*";
        }
        if (len == 2) {
            return name.charAt(0) + "*";
        }
        return name.charAt(0) + "*".repeat(len - 2) + name.charAt(len - 1);
    }

    private static String maskKeepEnds(String value, int prefixLen, int suffixLen) {
        int len = value.length();
        if (len <= 1) {
            return "*";
        }
        if (len <= prefixLen + suffixLen) {
            return value.charAt(0) + "*".repeat(len - 1);
        }
        int maskLen = len - prefixLen - suffixLen;
        return value.substring(0, prefixLen) + "*".repeat(maskLen) + value.substring(len - suffixLen);
    }
}
