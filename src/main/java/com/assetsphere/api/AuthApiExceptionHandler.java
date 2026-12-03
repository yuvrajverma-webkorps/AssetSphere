package com.assetsphere.api;

import com.assetsphere.api.dto.ApiErrorResponse;
import com.assetsphere.web.AuthController;
import jakarta.validation.ConstraintViolationException;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;
import java.util.List;

@RestControllerAdvice(assignableTypes = AuthController.class)
@Order(Ordered.HIGHEST_PRECEDENCE)
public class AuthApiExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ApiErrorResponse> invalid(MethodArgumentNotValidException ex) {
        List<ApiErrorResponse.FieldError> errors = ex.getBindingResult().getFieldErrors().stream()
            .map(error -> new ApiErrorResponse.FieldError(error.getField(), error.getDefaultMessage())).toList();
        return response(HttpStatus.BAD_REQUEST, "Request validation failed", errors);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    ResponseEntity<ApiErrorResponse> constraints(ConstraintViolationException ex) {
        List<ApiErrorResponse.FieldError> errors = ex.getConstraintViolations().stream()
            .map(error -> new ApiErrorResponse.FieldError(error.getPropertyPath().toString(),
                error.getMessage())).toList();
        return response(HttpStatus.BAD_REQUEST, "Request validation failed", errors);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    ResponseEntity<ApiErrorResponse> invalidOperation(IllegalArgumentException ex) {
        return response(HttpStatus.BAD_REQUEST, ex.getMessage(), List.of());
    }

    private ResponseEntity<ApiErrorResponse> response(HttpStatus status,
                                                      String message,
                                                      List<ApiErrorResponse.FieldError> errors) {
        return ResponseEntity.status(status).body(new ApiErrorResponse(false, message, errors, Instant.now()));
    }
}
