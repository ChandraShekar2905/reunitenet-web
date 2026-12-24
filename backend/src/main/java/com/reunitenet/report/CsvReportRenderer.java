package com.reunitenet.report;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.stream.Collectors;

/** Bridge pattern - concrete implementor: CSV for spreadsheets. Titles and headings become "# ..." rows. */
public class CsvReportRenderer implements ReportRendererAPI {
    private static final String BYTE_ORDER_MARK = "\uFEFF";      // tells Excel the file is UTF-8 (José, not JosÃ©)

    private final StringBuilder b = new StringBuilder(BYTE_ORDER_MARK);

    @Override public void begin(String title, String subtitle) { row(List.of("# " + title)); row(List.of("# " + subtitle)); }
    @Override public void heading(String text)                 { b.append("\r\n"); row(List.of("# " + text)); }
    @Override public void paragraph(String text)               { row(List.of(text)); }
    @Override public void facts(List<Fact> facts)              { facts.forEach(f -> row(List.of(f.label(), f.value()))); }
    @Override public void table(List<String> headers, List<List<String>> rows) { row(headers); rows.forEach(this::row); }
    @Override public byte[] finish()                           { return b.toString().getBytes(StandardCharsets.UTF_8); }

    private void row(List<String> cells) {
        b.append(cells.stream().map(CsvReportRenderer::cell).collect(Collectors.joining(","))).append("\r\n");
    }

    private static String cell(String value) {
        String v = isFormula(value) ? "'" + value : value;
        return v.matches("(?s).*[,\"\r\n].*") ? "\"" + v.replace("\"", "\"\"") + "\"" : v;
    }

    /**
     * CSV injection: a spreadsheet runs a cell starting with = + - or @, and names here are typed by users.
     * A leading ' makes it plain text. Phone numbers (+1 713 ...) and "-" are harmless and stay as they are.
     */
    private static boolean isFormula(String v) {
        return v.matches("(?s)[=+\\-@\t\r].*") && !v.matches("[+\\-][0-9 ().\\-]*");
    }
}
