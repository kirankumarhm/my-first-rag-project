package com.example.rag.exception;

import com.example.rag.util.RagConstants;
import org.springframework.http.HttpStatus;

/**
 * Thrown when input validation or document security checks fail.
 */
public class ValidationException extends RagException {

    public ValidationException(String message) {
        super(HttpStatus.BAD_REQUEST, RagConstants.ERROR_CODE_VALIDATION, message);
    }

    public ValidationException(String message, Throwable cause) {
        super(HttpStatus.BAD_REQUEST, RagConstants.ERROR_CODE_VALIDATION, message, cause);
    }
}
