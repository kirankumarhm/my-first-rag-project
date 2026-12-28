package com.example.rag.controller;

import com.example.rag.config.RagProperties;
import com.example.rag.dto.ErrorResponse;
import com.example.rag.dto.IngestionResponse;
import com.example.rag.dto.SearchResponse;
import com.example.rag.dto.SourceChunkResponse;
import com.example.rag.model.IngestionResult;
import com.example.rag.model.RetrievedChunk;
import com.example.rag.service.DocumentIngestionService;
import com.example.rag.service.VectorStoreService;
import com.example.rag.util.RagConstants;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * REST controller for ingesting PDF documents and inspecting raw semantic vector search.
 */
@Validated
@RestController
@RequestMapping(RagConstants.DOCUMENTS_BASE_PATH)
@Tag(name = "Document Ingestion & Search", description = "Upload PDF documents into the RAG vector store and test raw semantic similarity search.")
public class DocumentIngestionController {

    private final DocumentIngestionService ingestionService;
    private final VectorStoreService vectorStoreService;
    private final RagProperties properties;

    public DocumentIngestionController(
            DocumentIngestionService ingestionService,
            VectorStoreService vectorStoreService,
            RagProperties properties) {
        this.ingestionService = ingestionService;
        this.vectorStoreService = vectorStoreService;
        this.properties = properties;
    }

    @PostMapping(
            value = "/ingest",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    @Operation(
            summary = "Upload and ingest a PDF document",
            description = "Loads the PDF via Apache PDFBox, splits text into overlapping chunks, embeds them with Gemini, and persists vectors in the configured vector store."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Document ingested successfully",
                    content = @Content(schema = @Schema(implementation = IngestionResponse.class))),
            @ApiResponse(responseCode = "400", description = "Invalid file or unsupported format",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Resource not found",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "500", description = "Unexpected server error",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<IngestionResponse> ingest(
            @Parameter(description = "PDF file to ingest into the knowledge base", required = true)
            @RequestPart("file") MultipartFile file) {
        IngestionResult result = ingestionService.ingestUpload(file);
        IngestionResponse response = new IngestionResponse(
                result.documentId(),
                result.sourceName(),
                result.pagesRead(),
                result.chunksStored(),
                result.chunkSize(),
                result.chunkOverlap(),
                result.chunkingStrategy(),
                result.vectorStoreProvider(),
                result.ingestedAt(),
                result.durationMs());
        return ResponseEntity.ok(response);
    }

    @GetMapping(value = "/search", produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(
            summary = "Perform raw vector similarity search",
            description = "Embeds the query and returns the top-K matching chunks directly from the vector store without calling the LLM."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Matching chunks returned",
                    content = @Content(schema = @Schema(implementation = SearchResponse.class))),
            @ApiResponse(responseCode = "400", description = "Invalid query parameters",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Knowledge base resource not found",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "500", description = "Unexpected server error",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<SearchResponse> search(
            @Parameter(description = "Search query text", example = "remote work policy", required = true)
            @RequestParam("q") @NotBlank @Size(max = RagConstants.MAX_QUESTION_LENGTH) String query,
            @Parameter(description = "Maximum number of chunks to return", example = "2")
            @RequestParam(value = "topK", required = false)
            @Min(RagConstants.MIN_TOP_K) @Max(RagConstants.MAX_TOP_K) Integer topK) {
        int effectiveTopK = topK != null ? topK : properties.retrieval().topK();
        List<RetrievedChunk> chunks = vectorStoreService.search(query.trim(), effectiveTopK);
        List<SourceChunkResponse> matches = chunks.stream()
                .map(chunk -> new SourceChunkResponse(
                        chunk.id(),
                        chunk.source(),
                        chunk.pageNumber(),
                        chunk.chunkIndex(),
                        chunk.score(),
                        chunk.content()))
                .toList();
        return ResponseEntity.ok(new SearchResponse(query.trim(), matches.size(), matches));
    }
}
