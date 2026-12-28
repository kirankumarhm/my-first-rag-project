package com.example.rag.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;

/**
 * Response returned after successfully ingesting a PDF document into the vector store.
 */
@Schema(description = "PDF ingestion pipeline result summary")
public record IngestionResponse(
        @Schema(description = "Generated document ID", example = "a1b2c3d4-e5f6-7890-abcd-ef1234567890")
        String documentId,
        @Schema(description = "Sanitized PDF filename", example = "document.pdf")
        String sourceName,
        @Schema(description = "Number of PDF pages extracted", example = "4")
        int pagesRead,
        @Schema(description = "Number of text chunks embedded and stored", example = "12")
        int chunksStored,
        @Schema(description = "Chunk size in characters", example = "500")
        int chunkSize,
        @Schema(description = "Overlap between adjacent chunks in characters", example = "50")
        int chunkOverlap,
        @Schema(description = "Chunking strategy used", example = "RECURSIVE")
        String chunkingStrategy,
        @Schema(description = "Vector store backend used", example = "SIMPLE")
        String vectorStoreProvider,
        @Schema(description = "UTC ingestion timestamp", example = "2026-12-27T16:45:00Z")
        Instant ingestedAt,
        @Schema(description = "Total ingestion time in milliseconds", example = "1120")
        long durationMs
) {
}
