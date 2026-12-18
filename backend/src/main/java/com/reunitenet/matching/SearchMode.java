package com.reunitenet.matching;

/** The kinds of search a volunteer can run. Each mode is served by one AbstractMatchingPipeline bean. */
public enum SearchMode {
    STANDARD("Standard search"),
    CHILD_PRIORITY("Child-priority search");

    private final String label;

    SearchMode(String label) { this.label = label; }

    public String getLabel() { return label; }
}
