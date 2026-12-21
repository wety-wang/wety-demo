package com.wety.demo.core.validation;

import com.wety.demo.common.util.HtmlSanitizer;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@link NoHtmlValidator} 与 {@link HtmlSanitizer} 单元测试。
 */
class NoHtmlValidatorTest {

    private final NoHtmlValidator validator = new NoHtmlValidator();

    @Test
    void noHtmlValidator_shouldDetectTagsScriptsEventsAndAllowPlainMathText() {
        assertTrue(validator.isValid(null, null));
        assertTrue(validator.isValid("", null));
        assertTrue(validator.isValid("正常通知标题：预算 < 100万 且 > 50万", null));

        assertFalse(validator.isValid("<script>alert(1)</script>", null));
        assertFalse(validator.isValid("前后拼接文本<img src=x onerror=alert(1)>后缀", null));
        assertFalse(validator.isValid("点击链接 javascript:alert(1)", null));
        assertFalse(validator.isValid("伪造事件 onmouseover=alert(1)", null));
    }

    @Test
    void htmlSanitizer_shouldKeepSafeFormattingAndStripDangerousPayloads() {
        String safe = "<p>系统将于 <strong>今晚22:00</strong> 维护</p>";
        assertEquals(safe, HtmlSanitizer.sanitizeRichText(safe));

        String plainMultiline = "第一行通知\n第二行通知";
        assertEquals(plainMultiline, HtmlSanitizer.sanitizeRichText(plainMultiline));

        String malicious = "<p>正常内容</p><script>alert(1)</script><img src=\"https://example.com/a.png\" onerror=\"alert(1)\"><a href=\"javascript:alert(1)\">点我</a>";
        String cleaned = HtmlSanitizer.sanitizeRichText(malicious);
        assertFalse(cleaned.contains("<script"));
        assertFalse(cleaned.contains("onerror"));
        assertFalse(cleaned.contains("javascript:"));
        assertTrue(cleaned.contains("<p>正常内容</p>"));
    }
}
