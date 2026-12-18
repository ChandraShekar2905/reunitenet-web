package com.reunitenet.casestate;

/** The status a case reports through its state API (stored in reunification_case.status). */
public enum CaseStatus {
    OPEN("Open"), POSSIBLE_MATCH("Possible Match"), CONFIRMED("Confirmed"), REUNITED("Reunited");

    private final String label;

    CaseStatus(String label) { this.label = label; }

    public String getLabel() { return label; }
}
