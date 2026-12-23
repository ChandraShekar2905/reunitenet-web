package com.reunitenet.audit;

/**
 * Observer pattern - the event a service publishes when a user has changed something.
 * It does not say who: the listener asks Spring Security. caseId is null for actions on no single case.
 */
public record ActionPerformed(String caseId, String description) { }
