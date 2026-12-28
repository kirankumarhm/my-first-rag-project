package com.example.rag.service.chunker;

import com.example.rag.model.ChunkingStrategyType;
import java.util.List;
import org.springframework.ai.document.Document;

/**
 * Strategy interface for splitting extracted documents into embedding-friendly chunks.
 *
 * <p>Corresponds to Step 3 of the freeCodeCamp RAG tutorial.</p>
 */
public interface TextChunker {

    /**
     * Returns the strategy identifier implemented by this chunker.
     *
     * @return strategy enum value
     */
    ChunkingStrategyType strategyType();

    /**
     * Splits input documents into chunks respecting the configured size and overlap.
     *
     * @param documents extracted page-level documents
     * @param chunkSize target maximum size per chunk
     * @param chunkOverlap overlap retained between consecutive chunks
     * @return ordered list of chunked documents preserving source metadata
     */
    List<Document> chunk(List<Document> documents, int chunkSize, int chunkOverlap);
}
