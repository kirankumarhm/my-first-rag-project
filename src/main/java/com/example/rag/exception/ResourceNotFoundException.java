package com.example.rag.exception;

import com.example.rag.util.RagConstants;
import org.springframework.http.HttpStatus;

/**
 * Thrown when a requested document, resource, or knowledge base entry cannot be found.
 */
public class ResourceNotFoundException extends RagException {

    public ResourceNotFoundException(String message) {
        super(HttpStatus.NOT_FOUND, RagConstants.ERROR_CODE_NOT_FOUND, message);
    }
}
