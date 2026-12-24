package com.reunitenet.report;

import org.springframework.web.util.HtmlUtils;

import java.nio.charset.StandardCharsets;
import java.util.List;

/** Bridge pattern - concrete implementor: one self-contained HTML page that opens and prints from any browser. */
public class HtmlReportRenderer implements ReportRendererAPI {
    private static final String STYLE = """
            body { font: 15px/22px Inter, system-ui, sans-serif; margin: 48px auto; max-width: 900px; padding: 0 24px;
                   background: #faf9f5; color: #141413; }
            h1 { font-size: 26px; line-height: 31px; margin: 0; }
            h2 { font-size: 16px; margin: 32px 0 0; padding-bottom: 8px; border-bottom: 1px solid #dedcd1; }
            .subtitle { color: #5e5d59; margin: 4px 0 0; }
            table { border-collapse: collapse; width: 100%; }
            th, td { text-align: left; vertical-align: top; padding: 8px 12px 8px 0; border-bottom: 1px solid #dedcd1; }
            th { color: #5e5d59; font-weight: 400; font-size: 13px; }
            .facts th { width: 160px; }
            """;

    private final StringBuilder b = new StringBuilder();

    @Override
    public void begin(String title, String subtitle) {
        b.append("<!DOCTYPE html>\n<html lang=\"en\"><head><meta charset=\"utf-8\"><title>").append(esc(title))
                .append("</title><style>\n").append(STYLE).append("</style></head><body>\n<h1>").append(esc(title))
                .append("</h1>\n<p class=\"subtitle\">").append(esc(subtitle)).append("</p>\n");
    }

    @Override public void heading(String text)   { b.append("<h2>").append(esc(text)).append("</h2>\n"); }
    @Override public void paragraph(String text) { b.append("<p>").append(esc(text)).append("</p>\n"); }

    @Override
    public void facts(List<Fact> facts) {
        b.append("<table class=\"facts\">\n");
        for (Fact f : facts)
            b.append("<tr><th>").append(esc(f.label())).append("</th><td>").append(esc(f.value())).append("</td></tr>\n");
        b.append("</table>\n");
    }

    @Override
    public void table(List<String> headers, List<List<String>> rows) {
        b.append("<table>\n");
        row("th", headers);
        rows.forEach(r -> row("td", r));
        b.append("</table>\n");
    }

    @Override public byte[] finish() { return b.append("</body></html>\n").toString().getBytes(StandardCharsets.UTF_8); }

    private void row(String tag, List<String> cells) {
        b.append("<tr>");
        for (String c : cells) b.append('<').append(tag).append('>').append(esc(c)).append("</").append(tag).append('>');
        b.append("</tr>\n");
    }

    /** Users type these names and descriptions: escaped, "<script>" is shown as text instead of run. */
    private static String esc(String s) { return HtmlUtils.htmlEscape(s, "UTF-8"); }
}
