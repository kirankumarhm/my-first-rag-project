package com.example.rag.model;

import java.time.Instant;

/**
 * Domain outcome returned after ingesting a PDF document through the ETL pipeline.
 *
 * @param documentId logical identifier assigned to the ingested document
 * @param sourceName sanitized filename of the PDF document
 * @param pagesRead total number of pages extracted by PDFBox
 * @param chunksStored total number of vector chunks embedded and stored
 * @param chunkSize configured maximum chunk size in characters
 * @param chunkOverlap configured overlap between adjacent chunks in characters
 * @param chunkingStrategy strategy name used to split the text
 * @param vectorStoreProvider backend storing the resulting vectors
 * @param ingestedAt UTC timestamp of ingestion completion
 * @param durationMs total ingestion latency in milliseconds
 */
public record IngestionResult(
        String documentId,
        String sourceName,
        int pagesRead,
        int chunksStored,
        int chunkSize,
        int chunkOverlap,
        String chunkingStrategy,
        String vectorStoreProvider,
        Instant ingestedAt,
        long durationMs
) {
}
