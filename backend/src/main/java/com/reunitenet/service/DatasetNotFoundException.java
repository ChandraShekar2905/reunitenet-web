package com.reunitenet.service;

public class DatasetNotFoundException extends RuntimeException {
    public DatasetNotFoundException(String datasetId) { super("No import " + datasetId + ". It may have been deleted."); }
}
