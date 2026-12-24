package com.reunitenet.web;

import com.reunitenet.persistence.AuditEntryEntity;
import com.reunitenet.service.AuditService.AuditSlice;
import org.springframework.data.domain.Page;

import java.time.Instant;
import java.util.List;

/** One page of the audit trail, newest first. page counts from 0; total counts what the filters let through. */
public record AuditPageResponse(List<Entry> entries, int page, int totalPages, long total, List<String> usernames) {

    public record Entry(long id, Instant at, String username, String role, String caseId, String description) { }

    static AuditPageResponse of(AuditSlice slice) {
        Page<AuditEntryEntity> p = slice.entries();
        return new AuditPageResponse(p.getContent().stream()
                .map(e -> new Entry(e.getAuditId(), e.getAt(), e.getUsername(), e.getRole(), e.getCaseId(), e.getDescription()))
                .toList(), p.getNumber(), p.getTotalPages(), p.getTotalElements(), slice.usernames());
    }
}
