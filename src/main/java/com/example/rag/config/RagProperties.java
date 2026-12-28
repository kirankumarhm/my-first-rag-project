package com.example.rag.config;

import com.example.rag.model.ChunkingStrategyType;
import com.example.rag.model.VectorStoreProvider;
import com.example.rag.util.RagConstants;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Type-safe validated configuration properties for the entire RAG pipeline.
 *
 * <p>Replaces scattered {@code @Value} annotations with a structured contract mapped to
 * the {@code rag.*} namespace in {@code application.yml}.</p>
 */
@Validated
@ConfigurationProperties(prefix = "rag")
public record RagProperties(
        @Valid @NotNull Ingestion ingestion,
        @Valid @NotNull Retrieval retrieval,
        @Valid @NotNull VectorStore vectorStore,
        @Valid @NotNull Llm llm,
        @Valid @NotNull Security security
) {

    /**
     * Settings for document loading and chunking (Steps 2 and 3 of the tutorial).
     */
    public record Ingestion(
            @Min(50) @Max(10000) int chunkSize,
            @Min(0) @Max(5000) int chunkOverlap,
            @NotNull ChunkingStrategyType strategy,
            @Min(1) @Max(50) int pagesPerDocument,
            boolean autoIngestSample,
            @NotBlank String sampleResource,
            @NotBlank String allowedUploadRoot,
            @Positive long maxDocumentBytes,
            @Min(1) @Max(100) int batchSize,
            @Min(0) @Max(60000) long batchDelayMs,
            @Min(0) @Max(10) int maxRetries
    ) {
        public Ingestion {
            if (chunkOverlap >= chunkSize) {
                throw new IllegalArgumentException("rag.ingestion.chunk-overlap must be smaller than chunk-size");
            }
        }
    }

    /**
     * Settings for semantic similarity retrieval (Step 5 of the tutorial).
     */
    public record Retrieval(
            @Min(RagConstants.MIN_TOP_K) @Max(RagConstants.MAX_TOP_K) int topK,
            @DecimalMin("0.0") @DecimalMax("1.0") double similarityThreshold,
            @Min(1) @Max(300) int queryTimeoutSeconds
    ) {
    }

    /**
     * Vector store backend selection and connection settings (Step 4 of the tutorial).
     */
    public record VectorStore(
            @NotNull VectorStoreProvider provider,
            @Valid @NotNull SimpleStore simple,
            @Valid @NotNull Chroma chroma
    ) {
        /**
         * Configuration for local persistent {@code SimpleVectorStore}.
         */
        public record SimpleStore(@NotBlank String persistPath) {
        }

        /**
         * Configuration for external ChromaDB server.
         */
        public record Chroma(
                @NotBlank String baseUrl,
                @NotBlank String tenantName,
                @NotBlank String databaseName,
                @NotBlank String collectionName,
                boolean initializeSchema
        ) {
        }
    }

    /**
     * Provider-agnostic LLM and embedding model configuration (Steps 4 and 6 of the tutorial).
     */
    public record Llm(
            @NotBlank String chatProvider,
            @NotBlank String embeddingProvider,
            @NotBlank String chatModel,
            @NotBlank String embeddingModel,
            @DecimalMin("0.0") @DecimalMax("2.0") Double temperature
    ) {
    }

    /**
     * Web origin allow-list security settings.
     */
    public record Security(@NotNull List<String> allowedOrigins) {
    }
}
