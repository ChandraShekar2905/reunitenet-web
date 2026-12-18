package com.reunitenet.matching;

import com.reunitenet.model.MissingPersonReport;
import com.reunitenet.model.SurvivorRecord;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Child-priority search: children often cannot give their full name, so description
 * weighs more, the age tolerance is wider and the threshold is lower.
 */
@Component
class ChildPrioritySearchPipeline extends AbstractMatchingPipeline {

    @Override
    protected List<SurvivorRecord> filterCandidates(MissingPersonReport r, List<SurvivorRecord> all) {
        return all.stream()
                .filter(s -> s.profile().getApproxAge() < 18)    // minors (or unknown = -1)
                .toList();
    }

    @Override
    protected MatchingStrategyAPI buildStrategy() {
        return new WeightedCompositeStrategy()
                .add(new PhoneticNameStrategy(), 0.30)
                .add(new AgeRangeStrategy(3), 0.20)               // wider tolerance for children
                .add(new LocationStrategy(), 0.15)
                .add(new DescriptionKeywordStrategy(), 0.35)
                .add(new IncidentStrategy(), 0.05);
    }

    @Override protected double getMinimumScore() { return 0.35; }  // never miss a child

    @Override public SearchMode getMode() { return SearchMode.CHILD_PRIORITY; }
}
