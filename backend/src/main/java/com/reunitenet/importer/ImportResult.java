package com.reunitenet.importer;

/**
 * What one import did. datasetId is null when every record was already imported (nothing new stored).
 */
public record ImportResult(String datasetId, String fileName, ImportFormat format, String sourceName,
                           String facilityId, int recordsRead, int recordsAdded, int duplicatesSkipped) { }
