package com.reunitenet.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface DatasetRepository extends JpaRepository<DatasetEntity, String> {

    /** Next number for a DS-n id, from the sequence created in Flyway V3. */
    @Query(value = "SELECT nextval('dataset_id_seq')", nativeQuery = true)
    long nextIdNumber();
}
