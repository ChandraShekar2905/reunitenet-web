package com.reunitenet.service;

import com.reunitenet.persistence.DatasetRepository;
import com.reunitenet.persistence.ReunificationCaseRepository;
import com.reunitenet.persistence.ReviewRequestRepository;
import com.reunitenet.persistence.SurvivorRecordRepository;
import com.reunitenet.report.OperationStatistics;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Component;

/** Collects the operation's numbers: six small queries, however many survivors there are. Runs in the caller's transaction. */
@Component
class StatisticsReader {
    private final DatasetRepository datasets;
    private final SurvivorRecordRepository survivors;
    private final ReunificationCaseRepository cases;
    private final ReviewRequestRepository reviews;

    StatisticsReader(DatasetRepository datasets, SurvivorRecordRepository survivors, ReunificationCaseRepository cases,
                     ReviewRequestRepository reviews) {
        this.datasets = datasets;
        this.survivors = survivors;
        this.cases = cases;
        this.reviews = reviews;
    }

    OperationStatistics read(int maxCases) {
        return new OperationStatistics(datasets.count(), reviews.count(), cases.countByStatus(), survivors.countByRegion(),
                survivors.countByIncident(), cases.findNewestLines(Limit.of(maxCases)));
    }
}
