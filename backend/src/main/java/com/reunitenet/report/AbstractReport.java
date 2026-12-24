package com.reunitenet.report;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;

/**
 * Bridge pattern - Abstraction: a report has a renderer (the output format) and writes only through its primitives,
 * so report kinds and file formats can each grow without touching the other.
 * generate() is a Template Method: begin, body, finish.
 */
public abstract class AbstractReport {
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm 'UTC'").withZone(ZoneOffset.UTC);

    protected final ReportRendererAPI out;

    protected AbstractReport(ReportRendererAPI renderer) { this.out = renderer; }

    public final byte[] generate() {
        out.begin(getTitle(), getSubtitle());
        writeBody();
        return out.finish();
    }

    protected abstract String getTitle();
    protected abstract String getSubtitle();
    protected abstract void writeBody();

    /** The server doesn't know the reader's time zone, so files say UTC. */
    protected static String time(Instant at) { return TIME.format(at); }

    protected static String orDash(String s) { return s == null || s.isBlank() ? "-" : s; }
}
