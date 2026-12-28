package com.example.rag.service;

import com.example.rag.model.RetrievedChunk;
import java.util.List;
import org.springframework.ai.document.Document;

/**
 * Service abstraction over Spring AI's {@code VectorStore} encapsulating persistence,
 * semantic similarity search, and metadata mapping.
 */
public interface VectorStoreService {

    /**
     * Embeds and stores document chunks into the configured vector database.
     *
     * @param chunks chunked Spring AI documents to index
     */
    void addDocuments(List<Document> chunks);

    /**
     * Performs semantic similarity search for the given query.
     *
     * @param query natural language query text
     * @param topK maximum number of chunks to return
     * @return ordered list of matching chunks
     */
    List<RetrievedChunk> search(String query, int topK);

    /**
     * Performs semantic similarity search returning raw Spring AI {@link Document} objects.
     *
     * @param query natural language query text
     * @param topK maximum number of documents to return
     * @return matching Spring AI documents
     */
    List<Document> similaritySearch(String query, int topK);

    /**
     * Returns whether the backing vector store already has persisted data (used to avoid
     * duplicate auto-ingestion on application restart when using local storage).
     *
     * @return {@code true} if persisted vector data already exists
     */
    boolean hasPersistedData();
}
