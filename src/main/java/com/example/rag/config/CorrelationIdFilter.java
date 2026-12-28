package com.example.rag.config;

import com.example.rag.dto.ErrorResponse;
import com.example.rag.util.RagConstants;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Servlet filter that attaches an MDC {@code correlationId} to every request/response
 * and enforces strict {@code Origin} allow-listing on API endpoints to prevent DNS-rebinding.
 */
@Component
public class CorrelationIdFilter extends OncePerRequestFilter {

    private final Set<String> allowedOrigins;
    private final ObjectMapper objectMapper;

    public CorrelationIdFilter(RagProperties properties, ObjectMapper objectMapper) {
        this.allowedOrigins = Set.copyOf(properties.security().allowedOrigins());
        this.objectMapper = objectMapper;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {
        String correlationId = resolveCorrelationId(request);
        MDC.put(RagConstants.MDC_CORRELATION_ID, correlationId);
        response.setHeader(RagConstants.CORRELATION_ID_HEADER, correlationId);

        try {
            String origin = request.getHeader("Origin");
            if (origin != null && request.getRequestURI().startsWith(RagConstants.API_V1_BASE)
                    && !allowedOrigins.contains(origin)) {
                writeForbiddenOriginResponse(request, response, correlationId);
                return;
            }
            filterChain.doFilter(request, response);
        } finally {
            MDC.clear();
        }
    }

    private String resolveCorrelationId(HttpServletRequest request) {
        String incoming = request.getHeader(RagConstants.CORRELATION_ID_HEADER);
        if (incoming != null && !incoming.isBlank() && incoming.length() <= 64) {
            return incoming.trim();
        }
        return UUID.randomUUID().toString();
    }

    private void writeForbiddenOriginResponse(
            HttpServletRequest request, HttpServletResponse response, String correlationId) throws IOException {
        ErrorResponse body = new ErrorResponse(
                Instant.now(),
                HttpStatus.FORBIDDEN.value(),
                HttpStatus.FORBIDDEN.getReasonPhrase(),
                RagConstants.ERROR_CODE_FORBIDDEN_ORIGIN,
                "Origin header is not in the configured allow-list",
                request.getRequestURI(),
                correlationId,
                List.of());
        response.setStatus(HttpStatus.FORBIDDEN.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        objectMapper.writeValue(response.getOutputStream(), body);
    }
}
