package com.reunitenet.service;

public class CaseNotFoundException extends RuntimeException {
    public CaseNotFoundException(String caseId) { super("No case " + caseId); }
}
