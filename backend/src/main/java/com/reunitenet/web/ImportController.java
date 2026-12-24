package com.reunitenet.web;

import com.reunitenet.importer.ImportResult;
import com.reunitenet.importer.ImportService;
import com.reunitenet.importer.RecentImport;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

/** Upload a facility export (CSV, XML or legacy TXT) as multipart form field "file". */
@RestController
@RequestMapping("/api/imports")
public class ImportController {
    private final ImportService imports;

    public ImportController(ImportService imports) { this.imports = imports; }

    @GetMapping
    public List<RecentImport> recent() { return imports.recentImports(); }

    /** 201 Created when new records were stored; 200 OK when the file had nothing new. */
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ImportResult> upload(@RequestParam("file") MultipartFile file, Authentication user)
            throws IOException {
        String content = new String(file.getBytes(), StandardCharsets.UTF_8);
        ImportResult result = imports.importFile(file.getOriginalFilename(), content, user.getName());
        return ResponseEntity.status(result.datasetId() != null ? HttpStatus.CREATED : HttpStatus.OK).body(result);
    }
}
