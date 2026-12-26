package com.reunitenet.service;

/** The details given for an account are not acceptable, e.g. a password that is too short. */
public class InvalidAccountException extends RuntimeException {
    public InvalidAccountException(String message) { super(message); }
}
