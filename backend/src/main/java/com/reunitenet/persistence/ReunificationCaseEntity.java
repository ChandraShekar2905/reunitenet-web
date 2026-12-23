package com.reunitenet.persistence;

import com.reunitenet.casestate.CaseEvent;
import com.reunitenet.casestate.CaseStatus;
import com.reunitenet.casestate.ReunificationCase;
import com.reunitenet.model.MatchResult;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** The saved form of a ReunificationCase: its status, candidates and history. */
@Entity
@Table(name = "reunification_case")
public class ReunificationCaseEntity {
    @Id
    private String caseId;

    @OneToOne(fetch = FetchType.LAZY, optional = false, cascade = CascadeType.PERSIST)
    @JoinColumn(name = "report_id")
    private MissingPersonReportEntity report;

    @Enumerated(EnumType.STRING)
    private CaseStatus status;

    private int priority;                        // 1 = children, elderly, medical needs; 0 = normal
    private String confirmedRecordId;
    private Double confirmedScore;

    /** Optimistic locking: Hibernate adds "WHERE version = ?" to each update and fails if someone saved first. */
    @Version
    private long version;

    @JdbcTypeCode(SqlTypes.JSON)
    private List<CaseEvent> history = new ArrayList<>();

    /** cascade: saving the case saves its candidates; orphanRemoval: removing one from the list deletes its row. */
    @OneToMany(mappedBy = "reunificationCase", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<MatchResultEntity> candidates = new ArrayList<>();

    protected ReunificationCaseEntity() { }

    public ReunificationCaseEntity(ReunificationCase c, MissingPersonReportEntity report) {
        this.caseId = c.getCaseId();
        this.report = report;
        this.priority = c.getReport().isPriority() ? 1 : 0;
        apply(c);
    }

    /** Copies the case's current state onto this entity. */
    public void apply(ReunificationCase c) {
        this.status = c.getStatus();
        this.history = new ArrayList<>(c.getHistory());
        MatchResult confirmedMatch = c.getConfirmedMatch();
        this.confirmedRecordId = confirmedMatch == null ? null : confirmedMatch.recordId();
        this.confirmedScore = confirmedMatch == null ? null : confirmedMatch.totalScore();
        syncCandidates(c.getCandidates());
    }

    /** Update rows that stay, delete rows that went, insert new ones (keyed by record id). */
    private void syncCandidates(List<MatchResult> wanted) {
        Map<String, MatchResult> byId = wanted.stream()
                .collect(Collectors.toMap(MatchResult::recordId, Function.identity()));
        candidates.removeIf(e -> !byId.containsKey(e.getRecordId()));
        Map<String, MatchResultEntity> existing = candidates.stream()
                .collect(Collectors.toMap(MatchResultEntity::getRecordId, Function.identity()));
        for (MatchResult m : wanted) {
            MatchResultEntity e = existing.get(m.recordId());
            if (e == null) {
                e = new MatchResultEntity(this, m.recordId());
                candidates.add(e);
            }
            e.update(m.totalScore(), m.breakdown(), m.recordId().equals(confirmedRecordId));
        }
    }

    public String getCaseId()                      { return caseId; }
    public MissingPersonReportEntity getReport()   { return report; }
    public CaseStatus getStatus()                  { return status; }
    public String getConfirmedRecordId()           { return confirmedRecordId; }
    public List<CaseEvent> getHistory()            { return history; }
    public List<MatchResultEntity> getCandidates() { return candidates; }
}
