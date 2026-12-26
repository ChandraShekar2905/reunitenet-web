package com.reunitenet.persistence;

import com.reunitenet.report.OperationStatistics.CaseLine;
import com.reunitenet.report.OperationStatistics.StatusCount;

import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface ReunificationCaseRepository extends JpaRepository<ReunificationCaseEntity, String> {

    @Query(value = "SELECT nextval('case_id_seq')", nativeQuery = true)
    long nextIdNumber();

    /** Every case with its report and candidates in one query, for the case list. */
    @Query("select distinct c from ReunificationCaseEntity c join fetch c.report left join fetch c.candidates")
    List<ReunificationCaseEntity> findAllWithReportAndCandidates();

    /** Cases with at least one candidate from this dataset. A confirmed match is always one of the candidates. */
    @Query("select distinct c.caseId from ReunificationCaseEntity c join c.candidates m "
            + "join SurvivorRecordEntity s on s.recordId = m.id.recordId where s.datasetId = :datasetId")
    List<String> findIdsListingDataset(String datasetId);

    @Query("select new com.reunitenet.report.OperationStatistics$StatusCount(c.status, count(c)) from ReunificationCaseEntity c group by c.status")
    List<StatusCount> countByStatus();

    /** The newest cases as four plain columns, without their candidates or history. */
    @Query("select new com.reunitenet.report.OperationStatistics$CaseLine(c.caseId, r.fullName, c.status, f.name) "
            + "from ReunificationCaseEntity c join c.report r left join SurvivorRecordEntity s on s.recordId = c.confirmedRecordId "
            + "left join s.facility f order by r.dateReported desc, length(c.caseId) desc, c.caseId desc")
    List<CaseLine> findNewestLines(Limit limit);
}
