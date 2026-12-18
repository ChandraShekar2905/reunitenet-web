package com.reunitenet.casestate;

import java.time.Instant;

/** A volunteer's request that a coordinator review (and confirm) a candidate. Matches the review_request table. */
public record ReviewRequest(String recordId, double score, String requestedBy, Instant requestedAt) { }
