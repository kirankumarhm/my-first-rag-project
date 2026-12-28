package com.example.rag.exception;

import com.example.rag.util.RagConstants;
import org.springframework.http.HttpStatus;

/**
 * Thrown when calls to external AI or vector store dependencies fail.
 */
public class IntegrationException extends RagException {

    public IntegrationException(String message, Throwable cause) {
        super(HttpStatus.BAD_GATEWAY, RagConstants.ERROR_CODE_INTEGRATION, message, cause);
    }
}
