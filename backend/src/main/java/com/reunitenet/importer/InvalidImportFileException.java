package com.reunitenet.importer;

/** The file has a supported extension but its content cannot be read. */
public class InvalidImportFileException extends RuntimeException {
    public InvalidImportFileException(String fileName, Throwable cause) {
        super("Could not read " + fileName + ": " + cause.getMessage(), cause);
    }
}
