package com.reunitenet.persistence;

import jakarta.persistence.Embeddable;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.io.Serializable;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** One candidate of a case. Its primary key is the pair (case_id, record_id). */
@Entity
@Table(name = "match_result")
public class MatchResultEntity {

    /** A two-column primary key is an @Embeddable class with equals/hashCode. */
    @Embeddable
    public static class Key implements Serializable {
        private String caseId;
        private String recordId;

        protected Key() { }

        Key(String caseId, String recordId) { this.caseId = caseId; this.recordId = recordId; }

        @Override public boolean equals(Object o) {
            return o instanceof Key k && caseId.equals(k.caseId) && recordId.equals(k.recordId);
        }
        @Override public int hashCode() { return Objects.hash(caseId, recordId); }
    }

    @EmbeddedId
    private Key id;

    @MapsId("caseId")                            // the key's caseId is this relationship's foreign key
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "case_id")
    private ReunificationCaseEntity reunificationCase;

    private double totalScore;

    /** One strategy's score. Stored as a JSON array because JSONB objects do not keep key order. */
    public record ScorePart(String name, double score) { }

    @JdbcTypeCode(SqlTypes.JSON)                 // [{"name": "Phonetic Name", "score": 0.95}, ...]
    private List<ScorePart> breakdown;

    private boolean confirmed;

    protected MatchResultEntity() { }

    MatchResultEntity(ReunificationCaseEntity c, String recordId) {
        this.id = new Key(c.getCaseId(), recordId);
        this.reunificationCase = c;
    }

    void update(double totalScore, Map<String, Double> breakdown, boolean confirmed) {
        this.totalScore = totalScore;
        this.breakdown = breakdown.entrySet().stream().map(e -> new ScorePart(e.getKey(), e.getValue())).toList();
        this.confirmed = confirmed;
    }

    public String getRecordId()               { return id.recordId; }
    public double getTotalScore()             { return totalScore; }
    /** In strategy order, as the matching engine produced it. */
    public Map<String, Double> getBreakdown() {
        Map<String, Double> m = new LinkedHashMap<>();
        breakdown.forEach(p -> m.put(p.name(), p.score()));
        return m;
    }
    public boolean isConfirmed()              { return confirmed; }
}
