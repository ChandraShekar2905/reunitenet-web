package com.reunitenet.persistence;

import com.reunitenet.casestate.ReviewRequest;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

/** A pending review request; at most one per case (case_id is the primary key). */
@Entity
@Table(name = "review_request")
public class ReviewRequestEntity {
    @Id
    private String caseId;
    private String recordId;
    private Double score;
    private String requestedBy;                  // a username once logins exist (Milestone 5)
    private Instant requestedAt;

    protected ReviewRequestEntity() { }

    public static ReviewRequestEntity from(String caseId, ReviewRequest r) {
        ReviewRequestEntity e = new ReviewRequestEntity();
        e.caseId = caseId;
        e.recordId = r.recordId();
        e.score = r.score();
        e.requestedBy = r.requestedBy();
        e.requestedAt = r.requestedAt();
        return e;
    }

    public ReviewRequest toDomain() { return new ReviewRequest(recordId, score, requestedBy, requestedAt); }

    public String getCaseId() { return caseId; }
}
