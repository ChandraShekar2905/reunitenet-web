package com.reunitenet.importer;

/**
 * GoF Factory Method: each concrete factory creates the adapter for one file format.
 * Callers receive a SurvivorRecordSourceAPI and never name an adapter class (the adapters are package-private).
 * Adapters hold per-file state (the facility named in the header), so a new one is made for every file.
 */
public abstract class AbstractRecordSourceFactory {
    public abstract ImportFormat getFormat();

    /** e.g. ".csv" */
    public abstract String getFileExtension();

    public abstract SurvivorRecordSourceAPI getObject(String content);

    public boolean supports(String fileName) {
        return fileName != null && fileName.toLowerCase().endsWith(getFileExtension());
    }
}
