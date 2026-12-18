package com.reunitenet.importer;

import com.reunitenet.model.SurvivorRecord;

import java.io.IOException;
import java.util.List;

/** Adapter pattern Target: the one interface the system expects from every facility export. */
public interface SurvivorRecordSourceAPI {
    List<SurvivorRecord> fetchRecords() throws IOException;

    /** e.g. "Bayou City Convention Center Shelter (CSV)"; known after fetchRecords(). */
    String getSourceName();
}
