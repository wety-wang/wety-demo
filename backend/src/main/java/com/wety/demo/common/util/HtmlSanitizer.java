package com.wety.demo.common.util;

import org.apache.commons.lang3.StringUtils;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.safety.Safelist;

/**
 * 富文本 HTML 白名单清洗工具（基于 Jsoup）。
 *
 * <p>保留常见安全排版标签，自动剥离 {@code <script>}、{@code <iframe>}、
 * 内联 {@code on*} 事件以及非白名单链接协议（如 {@code javascript:}）。</p>
 */
public final class HtmlSanitizer {

    private static final Safelist RICH_TEXT_SAFELIST = buildRichTextSafelist();
    private static final Document.OutputSettings OUTPUT_SETTINGS = new Document.OutputSettings().prettyPrint(false);

    private HtmlSanitizer() {
    }

    private static Safelist buildRichTextSafelist() {
        Safelist safelist = Safelist.relaxed();
        safelist.addProtocols("a", "href", "http", "https", "mailto");
        safelist.addProtocols("img", "src", "http", "https");
        return safelist;
    }

    /**
     * 对富文本/公告正文执行白名单清洗，保留原始换行格式。
     *
     * @param raw 原始文本或 HTML
     * @return 清洗后的安全内容
     */
    public static String sanitizeRichText(String raw) {
        if (StringUtils.isBlank(raw)) {
            return raw;
        }
        return Jsoup.clean(raw, "", RICH_TEXT_SAFELIST, OUTPUT_SETTINGS).trim();
    }
}
