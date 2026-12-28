package com.example.rag.model;

/**
 * Supported vector database backends configured via {@code rag.vector-store.provider}.
 */
public enum VectorStoreProvider {
    /** Local in-memory vector store with optional JSON file persistence (zero external infra). */
    SIMPLE,
    /** External ChromaDB server matching the freeCodeCamp Python tutorial. */
    CHROMA
}
