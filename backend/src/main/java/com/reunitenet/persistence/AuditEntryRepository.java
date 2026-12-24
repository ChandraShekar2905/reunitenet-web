package com.reunitenet.persistence;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface AuditEntryRepository extends JpaRepository<AuditEntryEntity, Long> {

    /** Newest first. The Pageable says which slice to load; the Page also knows the total count. */
    Page<AuditEntryEntity> findAllByOrderByAuditIdDesc(Pageable slice);

    /** Everyone who appears in the trail, for the filter. */
    @Query("select distinct e.username from AuditEntryEntity e order by e.username")
    List<String> findUsernames();
}
