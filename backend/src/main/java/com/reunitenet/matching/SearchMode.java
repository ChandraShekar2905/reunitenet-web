package com.reunitenet.matching;

import com.reunitenet.model.MissingPersonReport;

/** The kinds of search a volunteer can run. Each mode is served by one AbstractMatchingPipeline bean. */
public enum SearchMode {
    STANDARD("Standard search"),
    CHILD_PRIORITY("Child-priority search");

    private final String label;

    SearchMode(String label) { this.label = label; }

    public String getLabel() { return label; }

    /** Child priority for minors, standard for everyone else. */
    public static SearchMode defaultFor(MissingPersonReport report) {
        return report.isChild() ? CHILD_PRIORITY : STANDARD;
    }
}
