package com.bakeyourtrip.common;

import java.net.URI;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/** Turns every REST failure into {@code application/problem+json}. */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger LOG = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(ApiException.class)
    ResponseEntity<ProblemDetail> api(ApiException e) {
        return ResponseEntity.status(e.status()).contentType(Problems.MEDIA_TYPE)
                .body(Problems.of(e.status(), e.code(), e.getMessage()));
    }

    @ExceptionHandler(AccessDeniedException.class)
    ResponseEntity<ProblemDetail> denied(AccessDeniedException e) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).contentType(Problems.MEDIA_TYPE)
                .body(Problems.of(HttpStatus.FORBIDDEN, "forbidden", "Access is denied"));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    ResponseEntity<ProblemDetail> illegalArgument(IllegalArgumentException e) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).contentType(Problems.MEDIA_TYPE)
                .body(Problems.of(HttpStatus.BAD_REQUEST, "bad_request", e.getMessage()));
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<ProblemDetail> unexpected(Exception e) {
        LOG.error("unhandled exception", e);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).contentType(Problems.MEDIA_TYPE)
                .body(Problems.of(HttpStatus.INTERNAL_SERVER_ERROR, "internal_error", "Unexpected error"));
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception ex, Object body, HttpHeaders headers,
            HttpStatusCode statusCode, WebRequest request) {
        HttpStatus status = HttpStatus.valueOf(statusCode.value());
        ProblemDetail pd = body instanceof ProblemDetail p ? p : Problems.of(status, code(status), status.getReasonPhrase());
        pd.setType(URI.create("urn:byt:problem:" + code(status)));
        pd.setTitle(status.getReasonPhrase());
        pd.setProperty("code", code(status));
        return ResponseEntity.status(statusCode).headers(headers).contentType(Problems.MEDIA_TYPE).body(pd);
    }

    private static String code(HttpStatus status) {
        return status.getReasonPhrase().toLowerCase().replace(' ', '_');
    }
}
