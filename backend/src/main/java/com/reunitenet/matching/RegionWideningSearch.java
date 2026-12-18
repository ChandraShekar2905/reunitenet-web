package com.reunitenet.matching;

import com.reunitenet.model.MatchResult;
import com.reunitenet.model.MissingPersonReport;
import com.reunitenet.model.SurvivorRecord;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Place-based search: start in the region where the person was last seen, widen to nearby regions,
 * and finally search everywhere, stopping as soon as a strong match appears.
 */
@Service
public class RegionWideningSearch {
    static final double NEARBY_KM = 900;
    static final double STRONG_MATCH = 0.75;
    static final String ALL_REGIONS = "All regions";

    private final Map<SearchMode, AbstractMatchingPipeline> pipelines = new EnumMap<>(SearchMode.class);

    /** Spring injects every AbstractMatchingPipeline bean it found; each one serves one SearchMode. */
    public RegionWideningSearch(List<AbstractMatchingPipeline> pipelines) {
        for (AbstractMatchingPipeline p : pipelines) this.pipelines.put(p.getMode(), p);
    }

    public Set<SearchMode> supportedModes() { return pipelines.keySet(); }

    public SearchOutcome search(MissingPersonReport report, SearchMode mode,
                                List<Region> regions, List<SurvivorRecord> survivors) {
        AbstractMatchingPipeline pipeline = pipelines.get(mode);
        if (pipeline == null) throw new IllegalArgumentException("No pipeline for " + mode);

        Optional<Region> origin = regions.stream()
                .filter(r -> r.regionId().equals(report.lastSeenRegionId())).findFirst();
        List<SearchOutcome.Step> steps = new ArrayList<>();
        List<MatchResult> results = List.of();
        String label = ALL_REGIONS;
        boolean widened = false;

        if (origin.isPresent()) {
            Region o = origin.get();
            List<Region> nearby = regions.stream()
                    .filter(r -> r == o || o.distanceKmTo(r) <= NEARBY_KM)
                    .sorted(Comparator.comparingDouble(r -> r == o ? -1 : o.distanceKmTo(r)))
                    .toList();
            List<List<Region>> levels = new ArrayList<>();
            levels.add(List.of(o));
            if (nearby.size() > 1) levels.add(nearby);
            for (int i = 0; i < levels.size(); i++) {
                List<Region> level = levels.get(i);
                results = pipeline.run(report, within(level, survivors));        // Template + Strategy
                label = i == 0 ? o.name() : o.name() + " + " + (level.size() - 1) + " nearby region(s)";
                steps.add(step(label, results));
                if (isStrong(results)) break;
                widened = true;
            }
        }
        if (origin.isEmpty() || !isStrong(results)) {
            results = pipeline.run(report, survivors);                           // nationwide
            label = ALL_REGIONS;
            steps.add(step(label, results));
            widened = origin.isPresent();
        }
        return new SearchOutcome(results, label, steps, widened, mode);
    }

    private static List<SurvivorRecord> within(List<Region> regions, List<SurvivorRecord> survivors) {
        Set<String> facilityIds = regions.stream()
                .flatMap(r -> r.facilityIds().stream()).collect(Collectors.toSet());
        return survivors.stream().filter(s -> facilityIds.contains(s.facilityId())).toList();
    }

    private static boolean isStrong(List<MatchResult> results) {
        return !results.isEmpty() && results.get(0).totalScore() >= STRONG_MATCH;
    }

    private static SearchOutcome.Step step(String scope, List<MatchResult> results) {
        return new SearchOutcome.Step(scope, results.size(), results.isEmpty() ? 0 : results.get(0).totalScore());
    }
}
