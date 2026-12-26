package com.reunitenet.service;

/** The request is well-formed, but the accounts as they are now do not allow it. */
public class AccountConflictException extends RuntimeException {
    public AccountConflictException(String message) { super(message); }
}
