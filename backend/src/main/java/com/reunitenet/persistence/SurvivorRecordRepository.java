package com.reunitenet.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;
import java.util.Set;

public interface SurvivorRecordRepository extends JpaRepository<SurvivorRecordEntity, String> {

    /** Which of these record ids are already stored (used to skip duplicates on re-import). */
    @Query("select s.recordId from SurvivorRecordEntity s where s.recordId in :ids")
    Set<String> findExistingIds(Collection<String> ids);

    @Query("select s from SurvivorRecordEntity s join fetch s.facility")
    List<SurvivorRecordEntity> findAllWithFacility();

    @Query("select s from SurvivorRecordEntity s join fetch s.facility where s.recordId in :ids")
    List<SurvivorRecordEntity> findAllWithFacilityByIds(Collection<String> ids);

    /** Survivors registered at each facility; facilities without any survivors are simply absent. */
    @Query("select s.facility.facilityId as facilityId, count(s) as survivors from SurvivorRecordEntity s "
            + "group by s.facility.facilityId")
    List<FacilityCount> countByFacility();
}
