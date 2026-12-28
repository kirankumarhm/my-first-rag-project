package com.example.rag.exception;

import com.example.rag.dto.ErrorResponse;
import com.example.rag.dto.FieldErrorDetail;
import com.example.rag.util.RagConstants;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import java.time.Instant;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/**
 * Centralized REST exception handler producing RFC 7807 / RFC 9457 Problem Details JSON responses.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(RagException.class)
    public ResponseEntity<ErrorResponse> handleRagException(RagException ex, HttpServletRequest request) {
        log.warn("Domain error [{}]: {}", ex.getErrorCode(), ex.getMessage());
        return buildResponse(ex.getStatus(), ex.getErrorCode(), ex.getMessage(), request, List.of());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidation(
            MethodArgumentNotValidException ex, HttpServletRequest request) {
        List<FieldErrorDetail> fieldErrors = ex.getBindingResult().getFieldErrors().stream()
                .map(error -> new FieldErrorDetail(
                        error.getField(),
                        error.getRejectedValue(),
                        error.getDefaultMessage()))
                .toList();
        String message = "Input validation failed on " + fieldErrors.size() + " field(s)";
        return buildResponse(HttpStatus.BAD_REQUEST, RagConstants.ERROR_CODE_VALIDATION, message, request, fieldErrors);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ErrorResponse> handleConstraintViolation(
            ConstraintViolationException ex, HttpServletRequest request) {
        List<FieldErrorDetail> fieldErrors = ex.getConstraintViolations().stream()
                .map(violation -> new FieldErrorDetail(
                        violation.getPropertyPath().toString(),
                        violation.getInvalidValue(),
                        violation.getMessage()))
                .toList();
        String message = "Constraint validation failed on " + fieldErrors.size() + " parameter(s)";
        return buildResponse(HttpStatus.BAD_REQUEST, RagConstants.ERROR_CODE_VALIDATION, message, request, fieldErrors);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleMalformedBody(
            HttpMessageNotReadableException ex, HttpServletRequest request) {
        return buildResponse(
                HttpStatus.BAD_REQUEST,
                RagConstants.ERROR_CODE_VALIDATION,
                "Request body is missing or contains invalid JSON",
                request,
                List.of());
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ErrorResponse> handleMaxUploadSize(
            MaxUploadSizeExceededException ex, HttpServletRequest request) {
        return buildResponse(
                HttpStatus.PAYLOAD_TOO_LARGE,
                RagConstants.ERROR_CODE_VALIDATION,
                "Uploaded document exceeds the maximum allowed file size",
                request,
                List.of());
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ErrorResponse> handleNoResourceFound(
            NoResourceFoundException ex, HttpServletRequest request) {
        log.debug("Resource not found: {}", request.getRequestURI());
        return buildResponse(
                HttpStatus.NOT_FOUND,
                RagConstants.ERROR_CODE_NOT_FOUND,
                "No endpoint or resource found for path: " + request.getRequestURI(),
                request,
                List.of());
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleUnexpected(Exception ex, HttpServletRequest request) {
        String correlationId = resolveCorrelationId();
        log.error("Unhandled exception [correlationId={}]", correlationId, ex);
        return buildResponse(
                HttpStatus.INTERNAL_SERVER_ERROR,
                RagConstants.ERROR_CODE_INTERNAL,
                "An unexpected error occurred. Reference correlationId: " + correlationId,
                request,
                List.of());
    }

    private ResponseEntity<ErrorResponse> buildResponse(
            HttpStatus status,
            String code,
            String message,
            HttpServletRequest request,
            List<FieldErrorDetail> fieldErrors) {
        ErrorResponse body = new ErrorResponse(
                Instant.now(),
                status.value(),
                status.getReasonPhrase(),
                code,
                message,
                request.getRequestURI(),
                resolveCorrelationId(),
                fieldErrors);
        return ResponseEntity.status(status).body(body);
    }

    private String resolveCorrelationId() {
        String correlationId = MDC.get(RagConstants.MDC_CORRELATION_ID);
        return correlationId != null ? correlationId : "unavailable";
    }
}
