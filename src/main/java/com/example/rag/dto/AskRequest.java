package com.example.rag.dto;

import com.example.rag.util.RagConstants;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Request payload for asking a grounded question against the ingested documents.
 */
@Schema(description = "Question request for the RAG pipeline")
public record AskRequest(
        @Schema(
                description = "Natural language question to answer using retrieved document context",
                example = "What are the key topics covered in the document?"
        )
        @NotBlank(message = "Question must not be blank")
        @Size(max = RagConstants.MAX_QUESTION_LENGTH, message = "Question must not exceed 2000 characters")
        String question,

        @Schema(
                description = "Optional override for the number of top matching chunks to retrieve (defaults to rag.retrieval.top-k)",
                example = "2"
        )
        @Min(value = RagConstants.MIN_TOP_K, message = "topK must be at least 1")
        @Max(value = RagConstants.MAX_TOP_K, message = "topK must not exceed 20")
        Integer topK
) {
}
