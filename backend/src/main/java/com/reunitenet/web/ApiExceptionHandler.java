package com.reunitenet.web;

import com.reunitenet.importer.InvalidImportFileException;
import com.reunitenet.importer.UnknownFacilityException;
import com.reunitenet.importer.UnsupportedFormatException;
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

    @ExceptionHandler({UnsupportedFormatException.class, InvalidImportFileException.class})
    ProblemDetail badFile(RuntimeException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage());
    }

    @ExceptionHandler(UnknownFacilityException.class)
    ProblemDetail unknownFacility(UnknownFacilityException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_CONTENT, e.getMessage());
    }
}
