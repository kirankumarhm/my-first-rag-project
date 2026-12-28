package com.example.rag.util;

/**
 * Centralized constants for the RAG pipeline to eliminate magic numbers and strings.
 */
public final class RagConstants {

    // API Versioning & Paths
    public static final String API_V1_BASE = "/api/v1";
    public static final String RAG_BASE_PATH = API_V1_BASE + "/rag";
    public static final String DOCUMENTS_BASE_PATH = API_V1_BASE + "/documents";

    // MDC & Tracing Headers
    public static final String CORRELATION_ID_HEADER = "X-Correlation-ID";
    public static final String MDC_CORRELATION_ID = "correlationId";
    public static final String MDC_DOCUMENT_NAME = "documentName";

    // Metadata Keys stored with every vector chunk
    public static final String META_SOURCE = "source";
    public static final String META_PAGE_NUMBER = "page_number";
    public static final String META_CHUNK_INDEX = "chunk_index";
    public static final String META_DOCUMENT_ID = "document_id";
    public static final String META_CHUNKER = "chunker_strategy";
    public static final String META_EMBEDDING_MODEL = "embedding_model";

    // Prompt Template (mirrors Step 5 of the freeCodeCamp tutorial)
    public static final String DEFAULT_SYSTEM_PROMPT = """
            Use the following pieces of context to answer the question at the end.
            If you don't know the answer based on the provided context, just say that you don't know.
            Do not try to make up an answer or rely on outside knowledge.
            """;

    public static final String CONTEXT_SEPARATOR = "\n\n";
    public static final String EMPTY_CONTEXT_FALLBACK = "No relevant context was found in the knowledge base.";

    // Supported Document Types & Defaults
    public static final String PDF_EXTENSION = ".pdf";
    public static final String PDF_CONTENT_TYPE = "application/pdf";
    public static final int DEFAULT_CHUNK_SIZE = 500;
    public static final int DEFAULT_CHUNK_OVERLAP = 50;
    public static final int DEFAULT_TOP_K = 2;
    public static final int DEFAULT_QUERY_TIMEOUT_SECONDS = 30;
    public static final long DEFAULT_MAX_DOCUMENT_BYTES = 20L * 1024L * 1024L;
    public static final double MIN_FREE_MEMORY_RATIO = 0.05;
    public static final int MAX_QUESTION_LENGTH = 2000;
    public static final int MIN_TOP_K = 1;
    public static final int MAX_TOP_K = 20;

    // Metric Names
    public static final String METRIC_INGESTION_COUNT = "rag.ingestion.documents";
    public static final String METRIC_INGESTION_CHUNKS = "rag.ingestion.chunks";
    public static final String METRIC_INGESTION_TIMER = "rag.ingestion.duration";
    public static final String METRIC_QUERY_COUNT = "rag.query.requests";
    public static final String METRIC_QUERY_TIMER = "rag.query.duration";
    public static final String METRIC_RETRIEVAL_EMPTY = "rag.retrieval.empty";

    // Error Codes (RFC 7807 / 9457)
    public static final String ERROR_CODE_VALIDATION = "VALIDATION_FAILED";
    public static final String ERROR_CODE_NOT_FOUND = "RESOURCE_NOT_FOUND";
    public static final String ERROR_CODE_BUSINESS_RULE = "BUSINESS_RULE_VIOLATION";
    public static final String ERROR_CODE_INTEGRATION = "INTEGRATION_FAILURE";
    public static final String ERROR_CODE_TIMEOUT = "SERVICE_TIMEOUT";
    public static final String ERROR_CODE_CONFLICT = "RESOURCE_CONFLICT";
    public static final String ERROR_CODE_FORBIDDEN_ORIGIN = "ORIGIN_NOT_ALLOWED";
    public static final String ERROR_CODE_INTERNAL = "INTERNAL_SERVER_ERROR";

    private RagConstants() {
        throw new UnsupportedOperationException("Utility class cannot be instantiated");
    }
}
