package com.reunitenet.persistence;

import com.reunitenet.importer.RecentImport;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface DatasetRepository extends JpaRepository<DatasetEntity, String> {

    /** Next number for a DS-n id, from the sequence created in Flyway V3. */
    @Query(value = "SELECT nextval('dataset_id_seq')", nativeQuery = true)
    long nextIdNumber();

    /** SELECT ... FOR UPDATE: another transaction locking the same dataset waits here. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select d from DatasetEntity d where d.datasetId = :datasetId")
    Optional<DatasetEntity> findLocked(String datasetId);

    /** Newest first, with the facility's name instead of its id, and the deletion request if there is one. */
    @Query("select new com.reunitenet.importer.RecentImport(d.datasetId, d.fileName, d.format, f.name, d.records, d.importedBy, d.importedAt, "
            + "q.requestedBy, q.requesterRole, q.reason, q.requestedAt) "
            + "from DatasetEntity d left join FacilityEntity f on f.facilityId = d.facilityId "
            + "left join DeletionRequestEntity q on q.datasetId = d.datasetId "
            + "order by d.importedAt desc, length(d.datasetId) desc, d.datasetId desc")
    List<RecentImport> findNewest(Limit limit);
}
