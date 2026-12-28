package com.example.rag.exception;

import com.example.rag.util.RagConstants;
import org.springframework.http.HttpStatus;

/**
 * Thrown when an operation violates a domain or resource safety rule.
 */
public class BusinessRuleViolationException extends RagException {

    public BusinessRuleViolationException(String message) {
        super(HttpStatus.UNPROCESSABLE_ENTITY, RagConstants.ERROR_CODE_BUSINESS_RULE, message);
    }
}
