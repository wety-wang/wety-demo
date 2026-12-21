package com.wety.demo.module.system.constant;

import java.util.Locale;

/**
 * 系统参数类型枚举。
 */
public enum SysConfigTypeEnum {

    /** 字符串类型。 */
    STRING("STRING", "字符串"),

    /** 数字类型。 */
    NUMBER("NUMBER", "数字"),

    /** 布尔类型。 */
    BOOLEAN("BOOLEAN", "布尔"),

    /** JSON 对象/数组类型。 */
    JSON("JSON", "JSON");

    private final String code;
    private final String label;

    SysConfigTypeEnum(String code, String label) {
        this.code = code;
        this.label = label;
    }

    public String getCode() {
        return code;
    }

    public String getLabel() {
        return label;
    }

    /**
     * 解析并校验参数类型编码（忽略大小写），为空时返回默认 {@link #STRING}。
     *
     * @param rawType 原始类型字符串
     * @return 规范化后的枚举值，不支持时返回 null
     */
    public static SysConfigTypeEnum resolve(String rawType) {
        if (rawType == null || rawType.isBlank()) {
            return STRING;
        }
        String normalized = rawType.trim().toUpperCase(Locale.ROOT);
        for (SysConfigTypeEnum item : values()) {
            if (item.code.equals(normalized)) {
                return item;
            }
        }
        return null;
    }
}
