package com.reunitenet.persistence;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AuditEntryRepository extends JpaRepository<AuditEntryEntity, Long> {

    /** Newest first. The Pageable says which slice to load; the Page also knows the total count. */
    Page<AuditEntryEntity> findAllByOrderByAuditIdDesc(Pageable slice);
}
