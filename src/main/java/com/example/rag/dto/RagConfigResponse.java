package com.example.rag.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Exposes the active non-sensitive RAG pipeline configuration for learning and diagnostics.
 */
@Schema(description = "Active non-sensitive RAG pipeline configuration")
public record RagConfigResponse(
        @Schema(description = "Active chat model provider (google-genai, openai, ollama)", example = "google-genai")
        String chatProvider,
        @Schema(description = "Active embedding model provider (google-genai, openai, ollama)", example = "google-genai")
        String embeddingProvider,
        @Schema(description = "Configured chat model", example = "gemini-3.5-flash-lite")
        String chatModel,
        @Schema(description = "Configured embedding model", example = "gemini-embedding-001")
        String embeddingModel,
        @Schema(description = "Active vector store backend", example = "SIMPLE")
        String vectorStoreProvider,
        @Schema(description = "Active chunking strategy", example = "RECURSIVE")
        String chunkingStrategy,
        @Schema(description = "Configured chunk size in characters", example = "500")
        int chunkSize,
        @Schema(description = "Configured chunk overlap in characters", example = "50")
        int chunkOverlap,
        @Schema(description = "Default top-K chunks retrieved per question", example = "2")
        int topK,
        @Schema(description = "Minimum similarity threshold", example = "0.0")
        double similarityThreshold
) {
}
