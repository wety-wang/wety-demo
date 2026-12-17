package com.wety.demo.common.excel;

import org.apache.commons.lang3.StringUtils;

import java.util.Set;

/**
 * Excel 单元格防公式注入处理工具。
 *
 * <p>对于以 {@code =}、{@code +}、{@code -}、{@code @}、{@code \t}、{@code \r} 开头的字符串，
 * 在导出前自动前置单引号 {@code '}，防止电子表格软件解析执行恶意公式。</p>
 *
 * @author wety
 */
public final class ExcelFormulaNeutralizer {

    private static final Set<Character> FORMULA_PREFIX_CHARS = Set.of('=', '+', '-', '@', '\t', '\r');

    private ExcelFormulaNeutralizer() {
    }

    /**
     * 对导出文本执行公式注入中和。
     *
     * @param value 原始文本
     * @return 安全文本
     */
    public static String neutralize(String value) {
        if (StringUtils.isEmpty(value)) {
            return value;
        }
        char first = value.charAt(0);
        if (FORMULA_PREFIX_CHARS.contains(first)) {
            return "'" + value;
        }
        return value;
    }
}
