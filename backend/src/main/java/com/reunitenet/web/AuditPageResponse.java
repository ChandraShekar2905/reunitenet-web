package com.reunitenet.web;

import com.reunitenet.persistence.AuditEntryEntity;
import org.springframework.data.domain.Page;

import java.time.Instant;
import java.util.List;

/** One page of the audit trail, newest first. page counts from 0. */
public record AuditPageResponse(List<Entry> entries, int page, int totalPages, long total) {

    public record Entry(long id, Instant at, String username, String role, String caseId, String description) { }

    static AuditPageResponse of(Page<AuditEntryEntity> p) {
        return new AuditPageResponse(p.getContent().stream()
                .map(e -> new Entry(e.getAuditId(), e.getAt(), e.getUsername(), e.getRole(), e.getCaseId(), e.getDescription()))
                .toList(), p.getNumber(), p.getTotalPages(), p.getTotalElements());
    }
}
