package com.wety.demo.core.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import org.apache.commons.lang3.StringUtils;

import java.util.regex.Pattern;

/**
 * {@link NoHtml} 注解校验实现。
 *
 * <p>使用 {@code Matcher#find()} 进行子串查找，避免整串匹配导致前后拼接文本漏检的问题。</p>
 */
public class NoHtmlValidator implements ConstraintValidator<NoHtml, String> {

    /** 匹配 HTML 标签或注释（如 <script>、</p>、<img ...>、<!-- ... -->）。 */
    private static final Pattern HTML_TAG_PATTERN =
            Pattern.compile("<\\s*(?:/\\s*[a-zA-Z][a-zA-Z0-9:-]*|[a-zA-Z][a-zA-Z0-9:-]*(?:\\s+[^>]*)?/?|!--[\\s\\S]*?--)>");

    /** 匹配危险脚本伪协议（如 javascript:、vbscript:、data:text/html）。 */
    private static final Pattern SCRIPT_PROTOCOL_PATTERN =
            Pattern.compile("(?i)(?:javascript|vbscript)\\s*:|data\\s*:\\s*text/html");

    /** 匹配内联 DOM 事件属性（如 onerror=、onload=、onclick=）。 */
    private static final Pattern INLINE_EVENT_PATTERN =
            Pattern.compile("(?i)\\bon[a-z]{2,24}\\s*=");

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        if (StringUtils.isBlank(value)) {
            return true;
        }
        return !containsUnsafeHtml(value);
    }

    /**
     * 判断文本中是否包含可疑 HTML 标签、脚本协议或内联事件。
     *
     * @param value 待校验文本
     * @return 是否包含危险内容
     */
    public static boolean containsUnsafeHtml(String value) {
        if (StringUtils.isBlank(value)) {
            return false;
        }
        return HTML_TAG_PATTERN.matcher(value).find()
                || SCRIPT_PROTOCOL_PATTERN.matcher(value).find()
                || INLINE_EVENT_PATTERN.matcher(value).find();
    }
}
