package com.reunitenet.web;

import jakarta.validation.constraints.NotBlank;

/** Body naming one of a case's candidates, e.g. {"recordId": "RC-0042"}. */
public record RecordIdRequest(@NotBlank String recordId) { }
