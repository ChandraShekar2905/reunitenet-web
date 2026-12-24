package com.reunitenet.report;

import com.reunitenet.audit.ActionType;
import com.reunitenet.casestate.CaseStatus;
import com.reunitenet.casestate.ReunificationCase;
import com.reunitenet.model.Gender;
import com.reunitenet.model.MatchResult;
import com.reunitenet.model.MissingPersonReport;
import com.reunitenet.persistence.AuditEntryEntity;
import com.reunitenet.report.OperationStatistics.CaseLine;
import com.reunitenet.report.OperationStatistics.IncidentCount;
import com.reunitenet.report.OperationStatistics.RegionCount;
import com.reunitenet.report.OperationStatistics.StatusCount;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.openpdf.text.pdf.PdfReader;
import org.openpdf.text.pdf.parser.PdfTextExtractor;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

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

    /** The file as text; a PDF is read back page by page, with line breaks turned into spaces. */
    private static String text(AbstractReport r) {
        byte[] file = r.generate();
        return isPdf(file) ? String.join(" ", pdfPages(file)) : new String(file, StandardCharsets.UTF_8);
    }

    private static boolean isPdf(byte[] file) { return new String(file, 0, 5, StandardCharsets.US_ASCII).equals("%PDF-"); }

    private static List<String> pdfPages(byte[] file) {
        try (PdfReader reader = new PdfReader(file)) {
            PdfTextExtractor extractor = new PdfTextExtractor(reader);
            List<String> pages = new ArrayList<>();
            for (int i = 1; i <= reader.getNumberOfPages(); i++)
                pages.add(extractor.getTextFromPage(i).replaceAll("\\s+", " "));
            return pages;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @ParameterizedTest
    @EnumSource(ReportFormat.class)
    void everyReportWorksInEveryFormat(ReportFormat format) {
        String summary = summary("Mohammad Rahman", format);
        for (String s : List.of("CASE-1", "Mohammad Rahman", "Texas Gulf Coast", "José Rahman", "94%", "Confirmed",
                "2026-11-12 15:00 UTC", "Open -> Possible Match".replace(">", format == ReportFormat.HTML ? "&gt;" : ">")))
            assertTrue(summary.contains(s), format + " lacks " + s);

        String audit = text(new AuditTrailReport(format.newRenderer(),
                List.of(new AuditEntryEntity(NOW, "coordinator", "COORDINATOR", ActionType.DECISION, "CASE-1", "Mark CASE-1 reunited")), 1, NOW));
        assertTrue(audit.contains("coordinator") && audit.contains("Mark CASE-1 reunited"));
        assertTrue(text(new AuditTrailReport(format.newRenderer(), List.of(), 0, NOW)).contains("Nothing recorded yet."));

        String statistics = text(new OperationStatisticsReport(format.newRenderer(), new OperationStatistics(2, 1,
                List.of(new StatusCount(CaseStatus.OPEN, 3)), List.of(new RegionCount("Texas Gulf Coast", 2, 17)),
                List.of(new IncidentCount(null, 17)), List.of(new CaseLine("CASE-3", "Mohammad Rahman", CaseStatus.OPEN, null))), NOW));
        for (String s : List.of("Texas Gulf Coast", "17", "Not given", "Mohammad Rahman", "The newest 1 of 3 cases."))
            assertTrue(statistics.contains(s), format + " lacks " + s);
        String empty = text(new OperationStatisticsReport(format.newRenderer(),
                new OperationStatistics(0, 0, List.of(), List.of(), List.of(), List.of()), NOW));
        assertTrue(empty.contains("No survivors registered yet.") && empty.contains("No cases yet."));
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
    void longPdfTablesContinueOnNewPagesWithTheirHeader() {
        List<AuditEntryEntity> many = IntStream.rangeClosed(1, 120)
                .mapToObj(i -> new AuditEntryEntity(NOW, "volunteer", "VOLUNTEER", ActionType.SEARCH, null, "Action " + i)).toList();
        List<String> pages = pdfPages(new AuditTrailReport(ReportFormat.PDF.newRenderer(), many, 120, NOW).generate());
        assertTrue(pages.size() > 1);
        for (int i = 0; i < pages.size(); i++) {
            assertTrue(pages.get(i).contains("Time User Role Case Action"), pages.get(i));
            assertTrue(pages.get(i).contains("Page " + (i + 1)));
        }
        assertTrue(pages.getLast().contains("Action 120"));
    }

    @Test
    void pdfPrintsAccentsAndCyrillicAndMarksWhatItCannotPrint() {
        String pdf = summary("Zoë Łukasz Олена 李", ReportFormat.PDF);
        assertTrue(pdf.contains("Zoë Łukasz Олена ?"), pdf);
    }

    @Test
    void htmlShowsTypedMarkupAsText() {
        String html = summary("<script>alert(1)</script>", ReportFormat.HTML);
        assertFalse(html.contains("<script>"));
        assertTrue(html.contains("&lt;script&gt;alert(1)&lt;/script&gt;"));
    }
}
