package com.reunitenet.persistence;

import com.reunitenet.importer.RecentImport;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface DatasetRepository extends JpaRepository<DatasetEntity, String> {

    /** Next number for a DS-n id, from the sequence created in Flyway V3. */
    @Query(value = "SELECT nextval('dataset_id_seq')", nativeQuery = true)
    long nextIdNumber();

    /** Newest first, with the facility's name instead of its id. */
    @Query("select new com.reunitenet.importer.RecentImport(d.datasetId, d.fileName, d.format, f.name, d.records, d.importedBy, d.importedAt) "
            + "from DatasetEntity d left join FacilityEntity f on f.facilityId = d.facilityId "
            + "order by d.importedAt desc, length(d.datasetId) desc, d.datasetId desc")
    List<RecentImport> findNewest(Limit limit);
}
