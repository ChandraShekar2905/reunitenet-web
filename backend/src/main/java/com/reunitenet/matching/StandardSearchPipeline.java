package com.reunitenet.matching;

import com.reunitenet.model.Gender;
import com.reunitenet.model.MissingPersonReport;
import com.reunitenet.model.SurvivorRecord;
import org.springframework.stereotype.Component;

import java.util.List;

/** Default search: names matter most; candidates of a different recorded gender are excluded. */
@Component
class StandardSearchPipeline extends AbstractMatchingPipeline {

    @Override
    protected List<SurvivorRecord> filterCandidates(MissingPersonReport r, List<SurvivorRecord> all) {
        Gender g = r.profile().getGender();
        return all.stream()
                .filter(s -> g == Gender.UNKNOWN
                        || s.profile().getGender() == Gender.UNKNOWN
                        || s.profile().getGender() == g)
                .toList();
    }

    @Override
    protected MatchingStrategyAPI buildStrategy() {
        return new WeightedCompositeStrategy()
                .add(new PhoneticNameStrategy(), 0.42)
                .add(new AgeRangeStrategy(2), 0.24)
                .add(new LocationStrategy(), 0.14)
                .add(new DescriptionKeywordStrategy(), 0.15)
                .add(new IncidentStrategy(), 0.05);
    }

    @Override public SearchMode getMode() { return SearchMode.STANDARD; }
}
