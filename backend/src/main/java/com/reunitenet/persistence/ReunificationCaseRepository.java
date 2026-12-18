package com.reunitenet.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface ReunificationCaseRepository extends JpaRepository<ReunificationCaseEntity, String> {

    @Query(value = "SELECT nextval('case_id_seq')", nativeQuery = true)
    long nextIdNumber();

    /** Every case with its report and candidates in one query, for the case list. */
    @Query("select distinct c from ReunificationCaseEntity c join fetch c.report left join fetch c.candidates")
    List<ReunificationCaseEntity> findAllWithReportAndCandidates();
}
