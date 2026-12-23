package com.reunitenet.persistence;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

/** One line of the audit trail. No setters: an entry never changes once written. */
@Entity
@Table(name = "audit_entry")
public class AuditEntryEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long auditId;
    private Instant at;
    private String username;
    private String role;                          // the role at that time, e.g. COORDINATOR
    private String caseId;                        // null when the action is not about one case
    private String description;

    protected AuditEntryEntity() { }

    public AuditEntryEntity(Instant at, String username, String role, String caseId, String description) {
        this.at = at;
        this.username = username;
        this.role = role;
        this.caseId = caseId;
        this.description = description;
    }

    public Long getAuditId()       { return auditId; }
    public Instant getAt()         { return at; }
    public String getUsername()    { return username; }
    public String getRole()        { return role; }
    public String getCaseId()      { return caseId; }
    public String getDescription() { return description; }
}
