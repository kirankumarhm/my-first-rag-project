package com.example.rag.exception;

import com.example.rag.util.RagConstants;
import org.springframework.http.HttpStatus;

/**
 * Thrown when an asynchronous RAG retrieval or generation request exceeds its timeout budget.
 */
public class ServiceTimeoutException extends RagException {

    public ServiceTimeoutException(String message, Throwable cause) {
        super(HttpStatus.GATEWAY_TIMEOUT, RagConstants.ERROR_CODE_TIMEOUT, message, cause);
    }
}
