package com.reunitenet.importer;

import org.springframework.stereotype.Component;

import java.util.List;

/**
 * The record-source factories the system knows. Spring injects every AbstractRecordSourceFactory bean,
 * so supporting a new format means adding one @Component factory, without editing this class (Open/Closed).
 */
@Component
public class RecordSourceCatalog {
    private final List<AbstractRecordSourceFactory> factories;

    public RecordSourceCatalog(List<AbstractRecordSourceFactory> factories) {
        this.factories = List.copyOf(factories);
    }

    /** The factory that can read a file with this name. */
    public AbstractRecordSourceFactory getFactory(String fileName) {
        return factories.stream().filter(f -> f.supports(fileName)).findFirst()
                .orElseThrow(() -> new UnsupportedFormatException(fileName));
    }
}
