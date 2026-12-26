package com.reunitenet.persistence;

import com.reunitenet.security.Role;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

/** Someone asked an administrator to delete a dataset; at most one per dataset. Postgres removes it with the dataset. */
@Entity
@Table(name = "deletion_request")
public class DeletionRequestEntity {
    @Id
    private String datasetId;
    private String requestedBy;

    @Enumerated(EnumType.STRING)
    private Role requesterRole;                  // the role at that time

    private String reason;
    private Instant requestedAt;

    protected DeletionRequestEntity() { }

    public DeletionRequestEntity(String datasetId, String requestedBy, Role requesterRole, String reason, Instant requestedAt) {
        this.datasetId = datasetId;
        this.requestedBy = requestedBy;
        this.requesterRole = requesterRole;
        this.reason = reason;
        this.requestedAt = requestedAt;
    }

    public String getDatasetId() { return datasetId; }
}
