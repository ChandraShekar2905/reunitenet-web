package com.reunitenet.report;

import com.reunitenet.casestate.ReunificationCase;
import com.reunitenet.model.Gender;
import com.reunitenet.model.MatchResult;
import com.reunitenet.model.MissingPersonReport;
import com.reunitenet.persistence.AuditEntryEntity;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;

import static com.reunitenet.TestData.*;
import static org.junit.jupiter.api.Assertions.*;

/** Bridge: every report kind in every format, no Spring needed. Ported from legacy Milestone2Test. */
class ReportRenderingTest {
    private static final Instant NOW = Instant.parse("2026-11-12T15:00:00Z");

    private static ReunificationCase caseOf(String name) {
        MissingPersonReport r = report(person(name, 10, Gender.MALE, "Harrisburg, Houston", "red jacket"), "TX-GULF", null);
        ReunificationCase c = new ReunificationCase("CASE-1", r, Clock.fixed(NOW, ZoneOffset.UTC));
        c.onMatchFound(List.of(
                new MatchResult(survivor("RC-0042", person("José Rahman", 10, Gender.MALE, "", ""), "BTR", null), 0.94, Map.of()),
                new MatchResult(survivor("RC-0043", person("Sam Rahman", 11, Gender.MALE, "", ""), "BTR", null), 0.61, Map.of())));
        c.confirmMatch("RC-0042");
        return c;
    }

    private static String summary(String name, ReportFormat format) {
        return text(new CaseSummaryReport(format.newRenderer(), caseOf(name), "Texas Gulf Coast", null));
    }

    private static String text(AbstractReport r) { return new String(r.generate(), StandardCharsets.UTF_8); }

    @ParameterizedTest
    @EnumSource(ReportFormat.class)
    void everyReportWorksInEveryFormat(ReportFormat format) {
        String summary = summary("Mohammad Rahman", format);
        for (String s : List.of("CASE-1", "Mohammad Rahman", "Texas Gulf Coast", "José Rahman", "94%", "Confirmed",
                "2026-11-12 15:00 UTC", "Open -> Possible Match".replace(">", format == ReportFormat.HTML ? "&gt;" : ">")))
            assertTrue(summary.contains(s), format + " lacks " + s);

        String audit = text(new AuditTrailReport(format.newRenderer(),
                List.of(new AuditEntryEntity(NOW, "coordinator", "COORDINATOR", "CASE-1", "Mark CASE-1 reunited")), 1, NOW));
        assertTrue(audit.contains("coordinator") && audit.contains("Mark CASE-1 reunited"));
        assertTrue(text(new AuditTrailReport(format.newRenderer(), List.of(), 0, NOW)).contains("Nothing recorded yet."));
    }

    @Test
    void csvQuotesCommasAndDefusesFormulas() {
        String csv = summary("=HYPERLINK(\"http://evil\")", ReportFormat.CSV);
        assertTrue(csv.startsWith("\uFEFF# Case summary - CASE-1\r\n"));
        assertTrue(csv.contains("Name,\"'=HYPERLINK(\"\"http://evil\"\")\"\r\n"), csv);
        assertTrue(csv.contains("Last seen,\"Harrisburg, Houston\"\r\n"));
        assertTrue(csv.contains("RC-0042,José Rahman,BTR facility,94%,Confirmed\r\n"));
        assertTrue(csv.contains("RC-0043,Sam Rahman,BTR facility,61%,-\r\n"));
    }

    @Test
    void csvLeavesPhoneNumbersAlone() {
        ReportRendererAPI csv = ReportFormat.CSV.newRenderer();
        csv.table(List.of("+1 713 555-0142", "+1+cmd|x", "@SUM(A1)", "-"), List.of());
        assertEquals("\uFEFF+1 713 555-0142,'+1+cmd|x,'@SUM(A1),-\r\n", new String(csv.finish(), StandardCharsets.UTF_8));
    }

    @Test
    void htmlShowsTypedMarkupAsText() {
        String html = summary("<script>alert(1)</script>", ReportFormat.HTML);
        assertFalse(html.contains("<script>"));
        assertTrue(html.contains("&lt;script&gt;alert(1)&lt;/script&gt;"));
    }
}
