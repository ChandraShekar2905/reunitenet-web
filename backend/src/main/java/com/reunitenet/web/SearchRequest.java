package com.reunitenet.web;

import com.reunitenet.matching.SearchMode;
import jakarta.validation.constraints.NotBlank;

/** Body of POST /api/matches/search. mode is optional: child-priority for minors, standard otherwise. */
public record SearchRequest(@NotBlank String caseId, SearchMode mode) { }
