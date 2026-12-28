package com.example.rag.service.impl;

import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import com.example.rag.config.RagProperties;
import com.example.rag.model.ChunkingStrategyType;
import com.example.rag.model.VectorStoreProvider;
import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.VectorStore;

class VectorStoreServiceImplTest {

    private VectorStore vectorStore;
    private VectorStoreServiceImpl service;

    @BeforeEach
    void setUp() {
        vectorStore = mock(VectorStore.class);
        RagProperties properties = new RagProperties(
                new RagProperties.Ingestion(500, 50, ChunkingStrategyType.RECURSIVE, 1, false,
                        "classpath:documents/sample.pdf", "./target/uploads",
                        20971520L, 25, 0L, 2),
                new RagProperties.Retrieval(2, 0.0, 10),
                new RagProperties.VectorStore(
                        VectorStoreProvider.CHROMA,
                        new RagProperties.VectorStore.SimpleStore("./target/test-store.json"),
                        new RagProperties.VectorStore.Chroma("http://localhost:8000", "default_tenant",
                                "default_database", "test_collection", true)),
                new RagProperties.Llm("google-genai", "google-genai", "gemini-3.5-flash-lite", "gemini-embedding-001", null),
                new RagProperties.Security(List.of("http://localhost:8080"))
        );
        service = new VectorStoreServiceImpl(vectorStore, properties);
    }

    @Test
    @DisplayName("should split large chunk list into configured batches")
    void shouldSplitDocumentsIntoBatches_whenCountExceedsBatchSize() {
        List<Document> docs = IntStream.range(0, 60)
                .mapToObj(i -> new Document("Chunk content " + i))
                .toList();

        service.addDocuments(docs);

        verify(vectorStore, times(3)).add(anyList());
    }

    @Test
    @DisplayName("should retry transient failure before succeeding")
    void shouldRetryBatch_whenVectorStoreThrowsTransientError() {
        List<Document> docs = List.of(new Document("Chunk 1"));
        doThrow(new RuntimeException("429 Too Many Requests"))
                .doNothing()
                .when(vectorStore).add(anyList());

        service.addDocuments(docs);

        verify(vectorStore, times(2)).add(anyList());
    }
}
