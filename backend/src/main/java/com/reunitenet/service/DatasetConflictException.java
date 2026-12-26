package com.reunitenet.service;

/** The dataset exists, but its deletion cannot be requested, declined or carried out as things are now. */
public class DatasetConflictException extends RuntimeException {
    public DatasetConflictException(String message) { super(message); }
}
