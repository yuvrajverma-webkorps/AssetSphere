package com.assetsphere.api;

import com.assetsphere.api.dto.ApiErrorResponse;
import jakarta.validation.ConstraintViolationException;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.List;
import java.util.NoSuchElementException;

@RestControllerAdvice(basePackages = "com.assetsphere.api")
@Order(Ordered.HIGHEST_PRECEDENCE)
public class ApiExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ApiErrorResponse> invalidBody(MethodArgumentNotValidException ex) {
        List<ApiErrorResponse.FieldError> errors = ex.getBindingResult().getFieldErrors().stream()
            .map(this::fieldError).toList();
        return response(HttpStatus.BAD_REQUEST, "Request validation failed", errors);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    ResponseEntity<ApiErrorResponse> invalidParameter(ConstraintViolationException ex) {
        List<ApiErrorResponse.FieldError> errors = ex.getConstraintViolations().stream()
            .map(v -> new ApiErrorResponse.FieldError(v.getPropertyPath().toString(), v.getMessage())).toList();
        return response(HttpStatus.BAD_REQUEST, "Request validation failed", errors);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ResponseEntity<ApiErrorResponse> unreadable(HttpMessageNotReadableException ex) {
        return response(HttpStatus.BAD_REQUEST, "Request body is missing or malformed", List.of());
    }

    @ExceptionHandler(AccessDeniedException.class)
    ResponseEntity<ApiErrorResponse> forbidden(AccessDeniedException ex) {
        return response(HttpStatus.FORBIDDEN, "Forbidden", List.of());
    }

    @ExceptionHandler(NoSuchElementException.class)
    ResponseEntity<ApiErrorResponse> missing(NoSuchElementException ex) {
        return response(HttpStatus.NOT_FOUND, "The requested resource was not found", List.of());
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    ResponseEntity<ApiErrorResponse> conflict(DataIntegrityViolationException ex) {
        return response(HttpStatus.CONFLICT, "The change conflicts with existing data", List.of());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    ResponseEntity<ApiErrorResponse> invalid(IllegalArgumentException ex) {
        return response(HttpStatus.BAD_REQUEST, safeMessage(ex, "The request is invalid"), List.of());
    }

    @ExceptionHandler(IllegalStateException.class)
    ResponseEntity<ApiErrorResponse> conflictState(IllegalStateException ex) {
        return response(HttpStatus.CONFLICT, safeMessage(ex, "The requested state change is not allowed"), List.of());
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<ApiErrorResponse> unexpected(Exception ex) {
        return response(HttpStatus.INTERNAL_SERVER_ERROR, "The request could not be completed", List.of());
    }

    private ApiErrorResponse.FieldError fieldError(FieldError error) {
        return new ApiErrorResponse.FieldError(error.getField(), error.getDefaultMessage());
    }

    private String safeMessage(RuntimeException ex, String fallback) {
        return ex.getMessage() == null || ex.getMessage().isBlank() ? fallback : ex.getMessage();
    }

    private ResponseEntity<ApiErrorResponse> response(HttpStatus status, String message,
                                                      List<ApiErrorResponse.FieldError> errors) {
        return ResponseEntity.status(status).body(new ApiErrorResponse(false,
            message,
            errors,
            java.time.Instant.now()));
    }
}
