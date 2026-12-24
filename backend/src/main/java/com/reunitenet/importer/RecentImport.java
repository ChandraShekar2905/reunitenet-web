package com.reunitenet.importer;

import java.time.Instant;

/** One stored import, for the list on the import page. recordsAdded leaves out the duplicates it skipped. */
public record RecentImport(String datasetId, String fileName, ImportFormat format, String facilityName,
                           int recordsAdded, String importedBy, Instant importedAt) { }
