package com.reunitenet.casestate;

import java.time.Instant;

/** One line of a case's history, e.g. "Open -> Possible Match". Stored in reunification_case.history (JSONB). */
public record CaseEvent(Instant at, String text) { }
