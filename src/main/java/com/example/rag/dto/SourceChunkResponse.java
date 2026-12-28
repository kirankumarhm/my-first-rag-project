package com.example.rag.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Citation metadata for a single retrieved document chunk.
 */
@Schema(description = "Retrieved source chunk used to ground the generated answer")
public record SourceChunkResponse(
        @Schema(description = "Unique chunk identifier in the vector store", example = "chunk-123e4567")
        String id,
        @Schema(description = "Originating PDF filename", example = "document.pdf")
        String source,
        @Schema(description = "1-indexed PDF page number", example = "2")
        Integer pageNumber,
        @Schema(description = "0-indexed chunk position", example = "0")
        Integer chunkIndex,
        @Schema(description = "Similarity score returned by the vector store", example = "0.84")
        Double score,
        @Schema(description = "Text excerpt of the retrieved chunk", example = "Retrieved paragraph text from the indexed PDF document.")
        String content
) {
}
