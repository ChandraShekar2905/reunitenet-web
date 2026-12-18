package com.reunitenet.service;

import com.reunitenet.casestate.ReunificationCase;
import com.reunitenet.matching.SearchOutcome;

/** A search run for a case, and the case after it took in the results. */
public record CaseSearch(SearchOutcome outcome, ReunificationCase reunificationCase) { }
