package com.reunitenet.report;

import org.springframework.http.MediaType;

import java.nio.charset.StandardCharsets;
import java.util.function.Supplier;

/**
 * The file formats on offer. Each export gets a new renderer: a renderer collects its output as it goes, and a
 * Spring bean is one object shared by all requests, so as a bean two exports at once would mix their text.
 */
public enum ReportFormat {
    CSV("csv", new MediaType("text", "csv", StandardCharsets.UTF_8), CsvReportRenderer::new),
    HTML("html", new MediaType(MediaType.TEXT_HTML, StandardCharsets.UTF_8), HtmlReportRenderer::new),
    PDF("pdf", MediaType.APPLICATION_PDF, PdfReportRenderer::new);

    private final String extension;
    private final MediaType mediaType;
    private final Supplier<ReportRendererAPI> renderer;

    ReportFormat(String extension, MediaType mediaType, Supplier<ReportRendererAPI> renderer) {
        this.extension = extension;
        this.mediaType = mediaType;
        this.renderer = renderer;
    }

    public String getExtension()           { return extension; }
    public MediaType getMediaType()        { return mediaType; }
    public ReportRendererAPI newRenderer() { return renderer.get(); }
}
