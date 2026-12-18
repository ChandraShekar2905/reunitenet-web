package com.reunitenet.casestate;

/** The case's current state does not allow this action (e.g. reuniting before a match is confirmed). */
public class InvalidTransitionException extends IllegalStateException {
    public InvalidTransitionException(String message) { super(message); }
}
