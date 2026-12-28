package com.example.rag.exception;

import com.example.rag.util.RagConstants;
import org.springframework.http.HttpStatus;

/**
 * Thrown when a resource conflicts with existing state.
 */
public class ConflictException extends RagException {

    public ConflictException(String message) {
        super(HttpStatus.CONFLICT, RagConstants.ERROR_CODE_CONFLICT, message);
    }
}
