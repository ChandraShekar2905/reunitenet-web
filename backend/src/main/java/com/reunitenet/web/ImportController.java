package com.reunitenet.web;

import com.reunitenet.importer.ImportResult;
import com.reunitenet.importer.ImportService;
import com.reunitenet.importer.RecentImport;
import com.reunitenet.service.DatasetDeletionService;
import com.reunitenet.service.DeletionImpact;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

/** Facility files: upload one (CSV, XML or legacy TXT, as multipart form field "file"), list them, delete one. */
@RestController
@RequestMapping("/api/imports")
public class ImportController {
    private final ImportService imports;
    private final DatasetDeletionService deletion;

    public ImportController(ImportService imports, DatasetDeletionService deletion) {
        this.imports = imports;
        this.deletion = deletion;
    }

    public record DeletionRequest(@Size(max = 300) String reason) { }

    @GetMapping
    public List<RecentImport> list(@RequestParam(defaultValue = "false") boolean all) { return imports.imports(all); }

    /** 201 Created when new records were stored; 200 OK when the file had nothing new. */
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ImportResult> upload(@RequestParam("file") MultipartFile file, Authentication user)
            throws IOException {
        String content = new String(file.getBytes(), StandardCharsets.UTF_8);
        ImportResult result = imports.importFile(file.getOriginalFilename(), content, user.getName());
        return ResponseEntity.status(result.datasetId() != null ? HttpStatus.CREATED : HttpStatus.OK).body(result);
    }

    @PostMapping("/{datasetId}/deletion-request")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void requestDeletion(@PathVariable String datasetId, @Valid @RequestBody DeletionRequest r, Authentication user) {
        deletion.request(datasetId, r.reason(), user.getName());
    }

    /** Keeps the dataset: the request goes, not the data. */
    @DeleteMapping("/{datasetId}/deletion-request")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void declineDeletion(@PathVariable String datasetId) { deletion.keep(datasetId); }

    @GetMapping("/{datasetId}/deletion-impact")
    public DeletionImpact deletionImpact(@PathVariable String datasetId) { return deletion.preview(datasetId); }

    /** Answers with what was changed; 409 if a confirmed or reunited case depends on the dataset. */
    @DeleteMapping("/{datasetId}")
    public DeletionImpact delete(@PathVariable String datasetId) { return deletion.delete(datasetId); }
}
