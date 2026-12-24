package com.reunitenet.service;

import com.reunitenet.audit.ActionType;
import com.reunitenet.persistence.AuditEntryEntity;
import com.reunitenet.persistence.AuditEntryRepository;
import org.springframework.data.domain.Example;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Reads the audit trail. Nothing here changes or deletes an entry; AuditListener does the writing. */
@Service
public class AuditService {
    public static final int PAGE_SIZE = 50;

    private final AuditEntryRepository entries;

    public AuditService(AuditEntryRepository entries) { this.entries = entries; }

    /** One page of entries, and everyone who can be filtered by. */
    public record AuditSlice(Page<AuditEntryEntity> entries, List<String> usernames) { }

    /**
     * Page 0 holds the newest entries. username and type narrow the trail; null means "any".
     * Query by Example: Spring Data builds the WHERE clause from the fields of a sample entity that are not null,
     * so one line covers all four combinations of the two filters.
     */
    @PreAuthorize("hasAuthority('VIEW_AUDIT')")
    @Transactional(readOnly = true)
    public AuditSlice page(int number, String username, ActionType type) {
        AuditEntryEntity wanted = new AuditEntryEntity(null, username, null, type, null, null);
        PageRequest slice = PageRequest.of(number, PAGE_SIZE, Sort.by("auditId").descending());
        return new AuditSlice(entries.findAll(Example.of(wanted), slice), entries.findUsernames());
    }
}
