package com.reunitenet.persistence;

import com.reunitenet.importer.ImportFormat;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

/** One imported facility file. */
@Entity
@Table(name = "dataset")
public class DatasetEntity {
    @Id
    private String datasetId;
    private String fileName;

    @Enumerated(EnumType.STRING)                 // stored as 'CSV', 'XML', 'LEGACY_TXT'
    private ImportFormat format;

    private String sourceName;
    private String facilityId;
    private int records;
    private String importedBy;                   // null until users exist (Milestone 5)
    private Instant importedAt;

    protected DatasetEntity() { }

    public DatasetEntity(String datasetId, String fileName, ImportFormat format, String sourceName,
                         String facilityId, int records, String importedBy, Instant importedAt) {
        this.datasetId = datasetId;
        this.fileName = fileName;
        this.format = format;
        this.sourceName = sourceName;
        this.facilityId = facilityId;
        this.records = records;
        this.importedBy = importedBy;
        this.importedAt = importedAt;
    }

    public String getDatasetId()     { return datasetId; }
    public String getFileName()      { return fileName; }
    public ImportFormat getFormat()  { return format; }
    public String getSourceName()    { return sourceName; }
    public String getFacilityId()    { return facilityId; }
    public int getRecords()          { return records; }
    public String getImportedBy()    { return importedBy; }
    public Instant getImportedAt()   { return importedAt; }
}
