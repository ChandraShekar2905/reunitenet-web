package com.reunitenet.persistence;

import com.reunitenet.report.OperationStatistics.IncidentCount;
import com.reunitenet.report.OperationStatistics.RegionCount;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;
import java.util.Set;

public interface SurvivorRecordRepository extends JpaRepository<SurvivorRecordEntity, String> {

    /** Which of these record ids are already stored (used to skip duplicates on re-import). */
    @Query("select s.recordId from SurvivorRecordEntity s where s.recordId in :ids")
    Set<String> findExistingIds(Collection<String> ids);

    @Query("select s.recordId from SurvivorRecordEntity s where s.datasetId = :datasetId")
    Set<String> findIdsByDataset(String datasetId);

    @Query("select s from SurvivorRecordEntity s join fetch s.facility")
    List<SurvivorRecordEntity> findAllWithFacility();

    @Query("select s from SurvivorRecordEntity s join fetch s.facility where s.recordId in :ids")
    List<SurvivorRecordEntity> findAllWithFacilityByIds(Collection<String> ids);

    /** Survivors registered at each facility; facilities without any survivors are simply absent. */
    @Query("select s.facility.facilityId as facilityId, count(s) as survivors from SurvivorRecordEntity s "
            + "group by s.facility.facilityId")
    List<FacilityCount> countByFacility();

    /** Survivors per region, most first, and how many of its facilities hold them. Postgres counts; no entity is loaded. */
    @Query("select new com.reunitenet.report.OperationStatistics$RegionCount(r.name, count(distinct f.facilityId), count(s)) "
            + "from SurvivorRecordEntity s join s.facility f join f.region r group by r.regionId, r.name order by count(s) desc, r.name")
    List<RegionCount> countByRegion();

    /** Survivors per incident, most first. The left join keeps survivors without an incident, as one group with a null name. */
    @Query("select new com.reunitenet.report.OperationStatistics$IncidentCount(i.name, count(s)) from SurvivorRecordEntity s "
            + "left join IncidentEntity i on i.incidentId = s.incidentId group by i.incidentId, i.name order by count(s) desc, i.name")
    List<IncidentCount> countByIncident();
}
