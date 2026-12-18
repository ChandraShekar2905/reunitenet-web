package com.reunitenet.importer;

import org.springframework.stereotype.Component;

/** Concrete factory: shelter spreadsheets exported as CSV. */
@Component
class CsvShelterSourceFactory extends AbstractRecordSourceFactory {
    @Override public ImportFormat getFormat()                         { return ImportFormat.CSV; }
    @Override public String getFileExtension()                        { return ".csv"; }
    @Override public SurvivorRecordSourceAPI getObject(String content) { return new CsvShelterAdapter(content); }
}
