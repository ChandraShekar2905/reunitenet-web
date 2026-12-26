package com.reunitenet.importer;

import com.reunitenet.security.Role;

import java.time.Instant;

/**
 * One stored import, for the list on the import page. recordsAdded leaves out the duplicates it skipped.
 * The deletion fields are null unless someone has asked an administrator to delete it.
 */
public record RecentImport(String datasetId, String fileName, ImportFormat format, String facilityName,
                           int recordsAdded, String importedBy, Instant importedAt,
                           String deletionRequestedBy, Role deletionRequesterRole, String deletionReason, Instant deletionRequestedAt) { }
