package com.reunitenet.report;

import java.util.List;

/**
 * Bridge pattern - Implementor: the few drawing primitives every output format provides.
 * Reports (the abstraction) are written once against these and work with any format.
 */
public interface ReportRendererAPI {
    void begin(String title, String subtitle);
    void heading(String text);
    void paragraph(String text);
    void facts(List<Fact> facts);
    void table(List<String> headers, List<List<String>> rows);
    byte[] finish();

    /** One labelled value, e.g. Name: Mohammad Rahman. */
    record Fact(String label, String value) { }
}
