package com.example.rag.controller;

import com.example.rag.dto.AskRequest;
import com.example.rag.dto.AskResponse;
import com.example.rag.dto.ErrorResponse;
import com.example.rag.dto.RagConfigResponse;
import com.example.rag.service.RagService;
import com.example.rag.util.RagConstants;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST controller exposing grounded question answering and active RAG pipeline configuration.
 */
@RestController
@RequestMapping(RagConstants.RAG_BASE_PATH)
@Tag(name = "RAG Query", description = "Ask grounded questions against ingested PDF documents using Gemini and vector retrieval.")
public class RagController {

    private final RagService ragService;

    public RagController(RagService ragService) {
        this.ragService = ragService;
    }


    /**
     *
     * @param request
     * @return
     */

    @PostMapping(value = "/ask", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(
            summary = "Ask a question using RAG",
            description = "Retrieves the top-K semantically similar document chunks, injects them into the grounding prompt, and generates an answer using Google Gemini."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Grounded answer generated successfully",
                    content = @Content(schema = @Schema(implementation = AskResponse.class))),
            @ApiResponse(responseCode = "400", description = "Invalid request payload",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Referenced resource not found",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "500", description = "Unexpected server error",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "502", description = "External AI or vector database error",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "504", description = "LLM generation timed out",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<AskResponse> ask(@Valid @RequestBody AskRequest request) {
        return ResponseEntity.ok(ragService.ask(request));
    }

    /**
     *
     * @return
     */

    @GetMapping(value = "/info", produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(
            summary = "Inspect active RAG pipeline configuration",
            description = "Returns non-sensitive configuration such as active Gemini models, chunk size, overlap, top-K, and vector store provider."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Pipeline configuration returned",
                    content = @Content(schema = @Schema(implementation = RagConfigResponse.class))),
            @ApiResponse(responseCode = "400", description = "Invalid request",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Configuration unavailable",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "500", description = "Unexpected server error",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<RagConfigResponse> info() {
        return ResponseEntity.ok(ragService.getConfiguration());
    }
}
