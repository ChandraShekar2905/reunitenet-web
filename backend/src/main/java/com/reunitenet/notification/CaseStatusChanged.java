package com.reunitenet.notification;

import com.reunitenet.casestate.CaseStatus;
import com.reunitenet.model.MissingPersonReport;

/** Observer pattern - the event CaseService publishes when a case has moved to another status. */
public record CaseStatusChanged(String caseId, CaseStatus status, MissingPersonReport report) { }
