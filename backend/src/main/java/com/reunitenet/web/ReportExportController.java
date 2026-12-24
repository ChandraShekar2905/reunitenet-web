package com.reunitenet.web;

import com.reunitenet.report.ReportFormat;
import com.reunitenet.service.ReportExportService;
import com.reunitenet.service.ReportExportService.ReportFile;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** File downloads: ?format=CSV, HTML or PDF. */
@RestController
public class ReportExportController {
    private final ReportExportService exports;

    public ReportExportController(ReportExportService exports) { this.exports = exports; }

    @GetMapping("/api/cases/{caseId}/export")
    public ResponseEntity<byte[]> caseSummary(@PathVariable String caseId, @RequestParam ReportFormat format) {
        return download(exports.caseSummary(caseId, format));
    }

    @GetMapping("/api/audit/export")
    public ResponseEntity<byte[]> auditTrail(@RequestParam ReportFormat format) {
        return download(exports.auditTrail(format));
    }

    @GetMapping("/api/statistics/export")
    public ResponseEntity<byte[]> operationStatistics(@RequestParam ReportFormat format) {
        return download(exports.operationStatistics(format));
    }

    /** "attachment" tells the browser to save the file under this name instead of showing it. */
    private static ResponseEntity<byte[]> download(ReportFile f) {
        return ResponseEntity.ok()
                .contentType(f.format().getMediaType())
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(f.fileName()).build().toString())
                .body(f.content());
    }
}
