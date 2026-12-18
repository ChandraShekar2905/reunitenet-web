package com.reunitenet.web;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Body of POST /api/reports. Only the missing person's name and the reporter's name are required. */
public record FileReportRequest(
        @NotBlank @Size(max = 200) String fullName,
        @Min(0) @Max(130) Integer age,
        String gender,                                   // "M", "F", "female", ... (lenient, as in facility files)
        @Size(max = 500) String lastKnownLocation,
        @Size(max = 2000) String description,
        String lastSeenRegionId,
        String incidentId,
        @NotBlank @Size(max = 200) String reporterName,
        @Size(max = 50) String reporterPhone,
        @Email String reporterEmail,
        @Size(max = 100) String relationship) { }
