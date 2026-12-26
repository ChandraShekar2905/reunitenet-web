package com.reunitenet.web;

import com.reunitenet.casestate.InvalidTransitionException;
import com.reunitenet.importer.InvalidImportFileException;
import com.reunitenet.importer.UnknownFacilityException;
import com.reunitenet.importer.UnsupportedFormatException;
import com.reunitenet.service.AccountConflictException;
import com.reunitenet.service.CaseNotFoundException;
import com.reunitenet.service.DatasetConflictException;
import com.reunitenet.service.DatasetNotFoundException;
import com.reunitenet.service.InvalidAccountException;
import com.reunitenet.service.UnknownReferenceException;
import com.reunitenet.service.UserNotFoundException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Turns domain exceptions into HTTP errors for every controller, as RFC 9457 "problem details" JSON:
 * {"status":400,"title":"Bad Request","detail":"Unsupported facility format: ..."}
 */
@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler({UnsupportedFormatException.class, InvalidImportFileException.class, UnknownReferenceException.class,
            InvalidAccountException.class})
    ProblemDetail badInput(RuntimeException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage());
    }

    @ExceptionHandler(UnknownFacilityException.class)
    ProblemDetail unknownFacility(UnknownFacilityException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_CONTENT, e.getMessage());
    }

    /** Wrong password, wrong role tab, unknown user, locked or disabled: one answer, so nothing leaks. */
    @ExceptionHandler(AuthenticationException.class)
    ProblemDetail loginFailed(AuthenticationException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED, "Sign-in failed: check your username, password and role.");
    }

    @ExceptionHandler({CaseNotFoundException.class, UserNotFoundException.class, DatasetNotFoundException.class})
    ProblemDetail notFound(RuntimeException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
    }

    /** The case's State refused the action, e.g. "Confirm the match before marking reunited." */
    @ExceptionHandler(InvalidTransitionException.class)
    ProblemDetail invalidTransition(InvalidTransitionException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, e.getMessage());
    }

    @ExceptionHandler({AccountConflictException.class, DatasetConflictException.class})
    ProblemDetail conflict(RuntimeException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, e.getMessage());
    }

    /** Two people changed the same case at once: the first one saved, this one must look again. */
    @ExceptionHandler(OptimisticLockingFailureException.class)
    ProblemDetail changedMeanwhile(OptimisticLockingFailureException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT,
                "This case was just changed by someone else. Reload the page and try again.");
    }
}
