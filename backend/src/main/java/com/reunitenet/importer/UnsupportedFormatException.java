package com.reunitenet.importer;

/** No factory can read this file (e.g. a .json upload). */
public class UnsupportedFormatException extends RuntimeException {
    public UnsupportedFormatException(String fileName) {
        super("Unsupported facility format: " + fileName + " (expected .csv, .xml or .txt)");
    }
}
