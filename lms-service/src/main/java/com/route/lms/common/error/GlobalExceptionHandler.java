package com.route.lms.common.error;

import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Turns every exception into the same JSON shape.
 * The parent class already catches the errors raised by Spring MVC itself.
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final String SERVER_ERROR_MESSAGE = "Something went wrong. Please try again later.";

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<Object> handleApiException(ApiException ex, HttpServletRequest request) {
        return build(ex.getStatus(), ex.getCode(), ex.getMessage(), request.getRequestURI(), null);
    }

    // @PreAuthorize rejected the user's role.
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<Object> handleAccessDenied(AccessDeniedException ex, HttpServletRequest request) {
        return build(HttpStatus.FORBIDDEN, "FORBIDDEN", "You are not allowed to do this",
                request.getRequestURI(), null);
    }

    // Last line of defence: a database constraint rejected the data.
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Object> handleDataIntegrity(DataIntegrityViolationException ex, HttpServletRequest request) {
        log.warn("Database constraint violated on {}", request.getRequestURI());
        return build(HttpStatus.CONFLICT, "DATA_CONFLICT", "The request conflicts with existing data",
                request.getRequestURI(), null);
    }

    // The details go to the log only. The client never sees a stack trace.
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Object> handleUnexpected(Exception ex, HttpServletRequest request) {
        log.error("Unexpected error on {}", request.getRequestURI(), ex);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR", SERVER_ERROR_MESSAGE,
                request.getRequestURI(), null);
    }

    // A request body or query parameters failed @Valid.
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
                                                                  HttpHeaders headers,
                                                                  HttpStatusCode status,
                                                                  WebRequest request) {
        Map<String, String> fieldErrors = new LinkedHashMap<>();
        ex.getBindingResult().getFieldErrors()
                .forEach(error -> fieldErrors.putIfAbsent(error.getField(),
                        // A binding failure means the text could not be converted, for example level=ABC.
                        error.isBindingFailure() ? "has an invalid value" : error.getDefaultMessage()));
        return build(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Some fields are not valid",
                pathOf(request), fieldErrors);
    }

    // All other Spring MVC errors: unreadable JSON, wrong method, unknown path and so on.
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception ex,
                                                             Object body,
                                                             HttpHeaders headers,
                                                             HttpStatusCode statusCode,
                                                             WebRequest request) {
        HttpStatus status = HttpStatus.valueOf(statusCode.value());
        if (status.is5xxServerError()) {
            log.error("Unexpected error on {}", pathOf(request), ex);
            return build(status, "INTERNAL_ERROR", SERVER_ERROR_MESSAGE, pathOf(request), null);
        }
        String message = status.getReasonPhrase();
        if (body instanceof ProblemDetail problem && problem.getDetail() != null) {
            message = problem.getDetail();
        } else if (ex instanceof ErrorResponse error && error.getBody().getDetail() != null) {
            message = error.getBody().getDetail();
        }
        return build(status, status.name(), message, pathOf(request), null);
    }

    private ResponseEntity<Object> build(HttpStatus status, String code, String message, String path,
                                         Map<String, String> fieldErrors) {
        ApiError error = new ApiError(Instant.now(), status.value(), code, message, path, fieldErrors);
        return ResponseEntity.status(status).body(error);
    }

    private String pathOf(WebRequest request) {
        return ((ServletWebRequest) request).getRequest().getRequestURI();
    }
}
