package com.example.rag.model;

/**
 * Supported text chunking algorithms selectable via {@code rag.ingestion.strategy}.
 */
public enum ChunkingStrategyType {
    /** Mirrors LangChain's {@code RecursiveCharacterTextSplitter} with paragraph/sentence fallbacks. */
    RECURSIVE,
    /** Splits text using Spring AI's {@code TokenTextSplitter}. */
    TOKEN
}
