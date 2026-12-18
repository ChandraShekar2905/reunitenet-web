package com.reunitenet.service;

/** A request names a region or incident that does not exist. */
public class UnknownReferenceException extends RuntimeException {
    public UnknownReferenceException(String what, String id) { super("Unknown " + what + ": " + id); }
}
