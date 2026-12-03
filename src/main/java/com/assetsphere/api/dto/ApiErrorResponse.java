package com.assetsphere.api.dto;

import java.time.Instant;
import java.util.List;

public record ApiErrorResponse(boolean success, String message, List<FieldError> errors, Instant timestamp) {

    public record FieldError(String field, String message) {

    }
}
