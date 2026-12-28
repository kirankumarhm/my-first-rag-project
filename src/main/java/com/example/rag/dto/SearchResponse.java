package com.example.rag.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/**
 * Response for raw semantic similarity search inspection without invoking the LLM.
 */
@Schema(description = "Raw vector similarity search response")
public record SearchResponse(
        @Schema(description = "Query text embedded for similarity lookup", example = "remote work policy")
        String query,
        @Schema(description = "Number of matching chunks returned", example = "2")
        int totalResults,
        @Schema(description = "Matched document chunks ordered by relevance")
        List<SourceChunkResponse> matches
) {
}
