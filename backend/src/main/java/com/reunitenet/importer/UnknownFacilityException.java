package com.reunitenet.importer;

/** The file names a facility that is not in the directory. */
public class UnknownFacilityException extends RuntimeException {
    public UnknownFacilityException(String facilityId, String facilityName) {
        super("Unknown facility " + (facilityId != null ? facilityId + " " : "") + "(" + facilityName
                + "): add it to the facility directory before importing its records.");
    }
}
