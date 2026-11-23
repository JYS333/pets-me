package com.ruoyi.pets.support;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.safety.Safelist;

/**
 * 协议正文富文本白名单过滤（契约 §5.41）。
 *
 * <p>协议内容由运营在管理端录入，最终在小程序 `rich-text` 渲染，属于可执行内容入口，
 * 因此入库和下发前都按白名单清洗：保留排版标签，去掉 `script`/`style`/`iframe` 等可执行节点、
 * 所有 `on*` 事件属性以及 `javascript:` 一类危险 URL。</p>
 */
public final class HtmlSanitizer
{
    /** 允许的排版标签；不放行 img/a 之外的交互能力，链接只允许 http(s)/mailto。 */
    private static final Safelist SAFELIST = Safelist.relaxed()
            .removeTags("img", "form", "input", "button", "select", "option", "textarea")
            .removeAttributes("a", "target")
            .addProtocols("a", "href", "http", "https", "mailto");

    private static final Document.OutputSettings OUTPUT = new Document.OutputSettings()
            .prettyPrint(false);

    private HtmlSanitizer()
    {
    }

    /**
     * 清洗一段 HTML。
     *
     * @param html 原始 HTML，可为 null
     * @return 白名单过滤后的 HTML；入参为 null 时返回空串
     */
    public static String clean(String html)
    {
        if (html == null || html.isBlank())
        {
            return "";
        }
        return Jsoup.clean(html, "", SAFELIST, OUTPUT);
    }

    /**
     * 判断正文是否有可见内容（过滤后只剩空白标签视为空）。
     *
     * @param html 原始 HTML
     * @return 有可见文字或媒体时为 true
     */
    public static boolean hasContent(String html)
    {
        String cleaned = clean(html);
        return !Jsoup.parse(cleaned).text().isBlank();
    }
}
