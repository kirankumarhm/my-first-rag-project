package com.example.rag.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Details for an individual field-level validation failure.
 */
@Schema(description = "Field-level validation error detail")
public record FieldErrorDetail(
        @Schema(description = "Name of the invalid field or parameter", example = "question")
        String field,
        @Schema(description = "Value that was rejected", example = "")
        Object rejectedValue,
        @Schema(description = "Human-readable validation message", example = "Question must not be blank")
        String message
) {
}
