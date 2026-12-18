package com.reunitenet.web;

import com.reunitenet.casestate.InvalidTransitionException;
import com.reunitenet.importer.InvalidImportFileException;
import com.reunitenet.importer.UnknownFacilityException;
import com.reunitenet.importer.UnsupportedFormatException;
import com.reunitenet.service.CaseNotFoundException;
import com.reunitenet.service.UnknownReferenceException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Turns domain exceptions into HTTP errors for every controller, as RFC 9457 "problem details" JSON:
 * {"status":400,"title":"Bad Request","detail":"Unsupported facility format: ..."}
 */
@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler({UnsupportedFormatException.class, InvalidImportFileException.class, UnknownReferenceException.class})
    ProblemDetail badFile(RuntimeException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage());
    }

    @ExceptionHandler(UnknownFacilityException.class)
    ProblemDetail unknownFacility(UnknownFacilityException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_CONTENT, e.getMessage());
    }

    @ExceptionHandler(CaseNotFoundException.class)
    ProblemDetail notFound(CaseNotFoundException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
    }

    /** The case's State refused the action, e.g. "Confirm the match before marking reunited." */
    @ExceptionHandler(InvalidTransitionException.class)
    ProblemDetail invalidTransition(InvalidTransitionException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, e.getMessage());
    }
}
