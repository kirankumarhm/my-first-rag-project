package com.example.rag.exception;

import org.springframework.http.HttpStatus;

/**
 * Base runtime exception for all domain errors in the RAG application.
 */
public abstract class RagException extends RuntimeException {

    private final HttpStatus status;
    private final String errorCode;

    /**
     * Creates a new domain exception.
     *
     * @param status HTTP status code mapped to the exception
     * @param errorCode stable machine-readable error code
     * @param message human-readable error description
     */
    protected RagException(HttpStatus status, String errorCode, String message) {
        super(message);
        this.status = status;
        this.errorCode = errorCode;
    }

    /**
     * Creates a new domain exception wrapping an underlying cause.
     *
     * @param status HTTP status code mapped to the exception
     * @param errorCode stable machine-readable error code
     * @param message human-readable error description
     * @param cause root cause exception
     */
    protected RagException(HttpStatus status, String errorCode, String message, Throwable cause) {
        super(message, cause);
        this.status = status;
        this.errorCode = errorCode;
    }

    /**
     * Returns the HTTP status associated with this error.
     *
     * @return HTTP status
     */
    public HttpStatus getStatus() {
        return status;
    }

    /**
     * Returns the stable machine-readable error code.
     *
     * @return error code string
     */
    public String getErrorCode() {
        return errorCode;
    }
}
