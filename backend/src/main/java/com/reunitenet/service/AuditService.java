package com.reunitenet.service;

import com.reunitenet.persistence.AuditEntryEntity;
import com.reunitenet.persistence.AuditEntryRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Reads the audit trail. Nothing here changes or deletes an entry; AuditListener does the writing. */
@Service
public class AuditService {
    public static final int PAGE_SIZE = 50;

    private final AuditEntryRepository entries;

    public AuditService(AuditEntryRepository entries) { this.entries = entries; }

    /** Page 0 holds the newest entries. */
    @PreAuthorize("hasAuthority('VIEW_AUDIT')")
    @Transactional(readOnly = true)
    public Page<AuditEntryEntity> page(int number) {
        return entries.findAllByOrderByAuditIdDesc(PageRequest.of(number, PAGE_SIZE));
    }
}
