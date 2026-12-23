package com.reunitenet.importer;

import java.util.Set;

/**
 * Observer pattern - the event ImportService publishes after storing new survivors.
 * It carries ids, not entities, so a listener loads fresh data in its own transaction.
 */
public record DatasetImported(String datasetId, String fileName, Set<String> addedRecordIds) { }
