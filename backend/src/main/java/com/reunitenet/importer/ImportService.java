package com.reunitenet.importer;

import com.reunitenet.audit.ActionPerformed;
import com.reunitenet.audit.ActionType;
import com.reunitenet.model.SurvivorRecord;
import com.reunitenet.persistence.DatasetEntity;
import com.reunitenet.persistence.DatasetRepository;
import com.reunitenet.persistence.FacilityEntity;
import com.reunitenet.persistence.FacilityRepository;
import com.reunitenet.persistence.IncidentEntity;
import com.reunitenet.persistence.IncidentRepository;
import com.reunitenet.persistence.SurvivorRecordEntity;
import com.reunitenet.persistence.SurvivorRecordRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Limit;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.time.Clock;
import java.time.DateTimeException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/** Imports one facility file: pick the adapter, read the records, link facilities, skip duplicates, save. */
@Service
public class ImportService {
    private static final int RECENT = 10;

    private final RecordSourceCatalog sources;
    private final FacilityRepository facilities;
    private final IncidentRepository incidents;
    private final DatasetRepository datasets;
    private final SurvivorRecordRepository survivors;
    private final Clock clock;
    private final ApplicationEventPublisher events;

    public ImportService(RecordSourceCatalog sources, FacilityRepository facilities, IncidentRepository incidents,
                         DatasetRepository datasets, SurvivorRecordRepository survivors, Clock clock,
                         ApplicationEventPublisher events) {
        this.sources = sources;
        this.facilities = facilities;
        this.incidents = incidents;
        this.datasets = datasets;
        this.survivors = survivors;
        this.clock = clock;
        this.events = events;
    }

    /** One transaction: either the whole file is stored, or nothing is. */
    @PreAuthorize("hasAuthority('IMPORT_DATA')")
    @Transactional
    public ImportResult importFile(String fileName, String content, String importedBy) {
        AbstractRecordSourceFactory factory = sources.getFactory(fileName);        // Factory Method
        SurvivorRecordSourceAPI source = factory.getObject(content);
        List<SurvivorRecord> records = read(fileName, source);                     // Adapter

        Map<String, FacilityEntity> facilityByRecord = new HashMap<>();
        for (SurvivorRecord r : records) facilityByRecord.put(r.recordId(), resolveFacility(r));

        Set<String> existing = survivors.findExistingIds(facilityByRecord.keySet());
        List<SurvivorRecord> added = records.stream().filter(r -> !existing.contains(r.recordId())).toList();
        String facilityId = records.isEmpty() ? null : facilityByRecord.get(records.get(0).recordId()).getFacilityId();
        if (added.isEmpty()) {
            return new ImportResult(null, fileName, factory.getFormat(), source.getSourceName(), facilityId,
                    records.size(), 0, records.size());
        }

        ensureIncidents(added);
        String datasetId = "DS-" + datasets.nextIdNumber();
        datasets.save(new DatasetEntity(datasetId, fileName, factory.getFormat(), source.getSourceName(),
                facilityId, added.size(), importedBy, clock.instant()));
        survivors.saveAll(added.stream()
                .map(r -> SurvivorRecordEntity.from(r, facilityByRecord.get(r.recordId()), datasetId)).toList());
        events.publishEvent(new ActionPerformed(ActionType.IMPORT, null, "Import " + fileName + " (" + added.size() + " people)"));
        events.publishEvent(new DatasetImported(datasetId, fileName,                // Observer: whoever listens reacts
                added.stream().map(SurvivorRecord::recordId).collect(Collectors.toUnmodifiableSet())));
        return new ImportResult(datasetId, fileName, factory.getFormat(), source.getSourceName(), facilityId,
                records.size(), added.size(), records.size() - added.size());
    }

    /** The latest ten imports, or all of them. A file with nothing new stored no dataset, so it is not in the list. */
    @PreAuthorize("hasAuthority('IMPORT_DATA')")
    @Transactional(readOnly = true)
    public List<RecentImport> imports(boolean all) {
        return datasets.findNewest(all ? Limit.unlimited() : Limit.of(RECENT));
    }

    private static List<SurvivorRecord> read(String fileName, SurvivorRecordSourceAPI source) {
        try {
            return source.fetchRecords();
        } catch (IOException | DateTimeException | IllegalArgumentException e) {   // bad XML, bad date, blank name
            throw new InvalidImportFileException(fileName, e);
        }
    }

    /** By facility id; older files without one are matched by facility name. */
    private FacilityEntity resolveFacility(SurvivorRecord r) {
        Optional<FacilityEntity> byId = r.facilityId() == null ? Optional.empty() : facilities.findById(r.facilityId());
        return byId.or(() -> r.facilityName() == null ? Optional.empty() : facilities.findByNameIgnoreCase(r.facilityName()))
                .orElseThrow(() -> new UnknownFacilityException(r.facilityId(), r.facilityName()));
    }

    /** Incident tags not in the directory are still kept, as their own unclassified incident. */
    private void ensureIncidents(List<SurvivorRecord> records) {
        records.stream().map(SurvivorRecord::incidentId).filter(Objects::nonNull).distinct()
                .filter(id -> !incidents.existsById(id))
                .forEach(id -> incidents.save(IncidentEntity.unclassified(id)));
    }
}
