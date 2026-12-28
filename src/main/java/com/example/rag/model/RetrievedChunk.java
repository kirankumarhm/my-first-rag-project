package com.example.rag.model;

/**
 * Domain representation of a document chunk returned from semantic similarity search.
 *
 * @param id vector store chunk identifier
 * @param content raw text content of the chunk
 * @param source originating document filename
 * @param pageNumber originating PDF page number (1-indexed), if available
 * @param chunkIndex zero-based sequential chunk index within the document/page
 * @param score similarity score provided by the vector store, if available
 */
public record RetrievedChunk(
        String id,
        String content,
        String source,
        Integer pageNumber,
        Integer chunkIndex,
        Double score
) {
}
