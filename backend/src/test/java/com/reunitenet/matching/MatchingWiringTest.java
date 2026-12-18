package com.reunitenet.matching;

import com.reunitenet.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

import java.util.EnumSet;

import static org.assertj.core.api.Assertions.assertThat;

/** Spring found both pipeline beans by component scanning and injected them into the search service. */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class MatchingWiringTest {

    private final RegionWideningSearch search;

    @Autowired
    MatchingWiringTest(RegionWideningSearch search) {
        this.search = search;
    }

    @Test
    void everySearchModeHasAPipelineBean() {
        assertThat(search.supportedModes()).isEqualTo(EnumSet.allOf(SearchMode.class));
    }
}
