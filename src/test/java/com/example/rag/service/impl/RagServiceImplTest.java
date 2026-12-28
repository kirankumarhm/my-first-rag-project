package com.example.rag.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.example.rag.config.RagProperties;
import com.example.rag.dto.AskRequest;
import com.example.rag.dto.AskResponse;
import com.example.rag.dto.RagConfigResponse;
import com.example.rag.model.ChunkingStrategyType;
import com.example.rag.model.VectorStoreProvider;
import com.example.rag.service.VectorStoreService;
import com.example.rag.util.RagConstants;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.document.Document;

class RagServiceImplTest {

    private VectorStoreService vectorStoreService;
    private ChatClient chatClient;
    private RagServiceImpl ragService;

    @BeforeEach
    void setUp() {
        vectorStoreService = mock(VectorStoreService.class);
        chatClient = mock(ChatClient.class);

        RagProperties properties = new RagProperties(
                new RagProperties.Ingestion(500, 50, ChunkingStrategyType.RECURSIVE, 1, false,
                        "classpath:documents/sample.pdf", "./target/uploads",
                        20971520L, 25, 0L, 2),
                new RagProperties.Retrieval(2, 0.0, 10),
                new RagProperties.VectorStore(
                        VectorStoreProvider.SIMPLE,
                        new RagProperties.VectorStore.SimpleStore("./target/test-store.json"),
                        new RagProperties.VectorStore.Chroma("http://localhost:8000", "default_tenant",
                                "default_database", "rag_documents", true)),
                new RagProperties.Llm("google-genai", "google-genai", "gemini-3.5-flash-lite", "gemini-embedding-001", null),
                new RagProperties.Security(List.of("http://localhost:8080"))
        );

        ragService = new RagServiceImpl(vectorStoreService, chatClient, properties, new SimpleMeterRegistry());
    }

    @Test
    @DisplayName("should retrieve matching chunks and return grounded answer with citations")
    @SuppressWarnings("unchecked")
    void shouldReturnGroundedAnswerWithCitations_whenDocumentsMatch() {
        Document matchedDoc = Document.builder()
                .id("chunk-1")
                .text("Retrieval-augmented generation grounds LLM answers in retrieved documents.")
                .metadata(Map.of(
                        RagConstants.META_SOURCE, "sample.pdf",
                        RagConstants.META_PAGE_NUMBER, 2,
                        RagConstants.META_CHUNK_INDEX, 0))
                .score(0.91)
                .build();

        when(vectorStoreService.similaritySearch(eq("What is RAG?"), eq(2)))
                .thenReturn(List.of(matchedDoc));

        ChatClient.ChatClientRequestSpec requestSpec = mock(ChatClient.ChatClientRequestSpec.class);
        ChatClient.CallResponseSpec callSpec = mock(ChatClient.CallResponseSpec.class);
        when(chatClient.prompt()).thenReturn(requestSpec);
        when(requestSpec.user(any(Consumer.class))).thenReturn(requestSpec);
        when(requestSpec.call()).thenReturn(callSpec);
        when(callSpec.content()).thenReturn("RAG grounds LLM answers in retrieved documents.");

        AskResponse response = ragService.ask(new AskRequest("What is RAG?", null));

        assertThat(response.answer()).isEqualTo("RAG grounds LLM answers in retrieved documents.");
        assertThat(response.sources()).hasSize(1);
        assertThat(response.sources().get(0).source()).isEqualTo("sample.pdf");
        assertThat(response.sources().get(0).pageNumber()).isEqualTo(2);
        assertThat(response.chatModel()).isEqualTo("gemini-3.5-flash-lite");
        assertThat(response.vectorStoreProvider()).isEqualTo("SIMPLE");
    }

    @Test
    @DisplayName("should expose active non-sensitive RAG pipeline configuration")
    void shouldReturnConfigurationSnapshot() {
        RagConfigResponse config = ragService.getConfiguration();

        assertThat(config.chatProvider()).isEqualTo("google-genai");
        assertThat(config.embeddingProvider()).isEqualTo("google-genai");
        assertThat(config.chatModel()).isEqualTo("gemini-3.5-flash-lite");
        assertThat(config.embeddingModel()).isEqualTo("gemini-embedding-001");
        assertThat(config.chunkSize()).isEqualTo(500);
        assertThat(config.chunkOverlap()).isEqualTo(50);
        assertThat(config.topK()).isEqualTo(2);
    }
}
