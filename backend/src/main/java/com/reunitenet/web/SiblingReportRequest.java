package com.reunitenet.web;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Body of POST /api/cases/{caseId}/siblings: only what differs from the original report; the rest is copied. */
public record SiblingReportRequest(
        @NotBlank @Size(max = 200) String fullName,
        @Min(0) @Max(130) Integer age,
        String gender,                                   // lenient, as in FileReportRequest
        @Size(max = 2000) String description) { }
