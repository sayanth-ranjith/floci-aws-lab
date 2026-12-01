package com.flocilab.orders.web;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import com.flocilab.orders.invoice.InvalidInvoiceException;
import com.flocilab.orders.storage.StorageException;

/**
 * Maps exceptions to RFC 9457 problem responses. The base class already handles Spring MVC's
 * own errors (missing "file" part = 400, file over the size limit = 413, ...).
 */
@RestControllerAdvice
class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(InvalidInvoiceException.class)
    ProblemDetail handleInvalidInvoice(InvalidInvoiceException e) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage());
        problem.setTitle("Invalid invoice");
        return problem;
    }

    @ExceptionHandler(StorageException.class)
    ProblemDetail handleStorageFailure(StorageException e) {
        // Log the cause, but don't leak bucket names or SDK details to the client.
        log.error("Storage failure", e);
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_GATEWAY, "The file could not be stored. Please try again later.");
        problem.setTitle("Storage unavailable");
        return problem;
    }
}
