package com.example.rag.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.List;

/**
 * Unified RFC 7807 / RFC 9457 Problem Details error response returned by {@code @RestControllerAdvice}.
 */
@Schema(description = "Standardized RFC 7807 / 9457 error response payload")
public record ErrorResponse(
        @Schema(description = "UTC timestamp when the error occurred", example = "2026-12-27T16:45:00Z")
        Instant timestamp,
        @Schema(description = "HTTP status code", example = "400")
        int status,
        @Schema(description = "HTTP status reason phrase", example = "Bad Request")
        String error,
        @Schema(description = "Stable application error code", example = "VALIDATION_FAILED")
        String code,
        @Schema(description = "Human-readable summary message", example = "Input validation failed on 1 field(s)")
        String message,
        @Schema(description = "Request path where the error occurred", example = "/api/v1/rag/ask")
        String path,
        @Schema(description = "MDC correlation ID for tracing logs", example = "550e8400-e29b-41d4-a716-446655440000")
        String correlationId,
        @Schema(description = "Optional list of field-level validation errors")
        List<FieldErrorDetail> fieldErrors
) {
}
