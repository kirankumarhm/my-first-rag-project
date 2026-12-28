package com.example.rag.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.rag.config.CorrelationIdFilter;
import com.example.rag.config.RagProperties;
import com.example.rag.dto.AskResponse;
import com.example.rag.dto.RagConfigResponse;
import com.example.rag.dto.SourceChunkResponse;
import com.example.rag.exception.GlobalExceptionHandler;
import com.example.rag.model.ChunkingStrategyType;
import com.example.rag.model.VectorStoreProvider;
import com.example.rag.service.RagService;
import com.example.rag.util.RagConstants;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = RagController.class)
@Import({GlobalExceptionHandler.class, CorrelationIdFilter.class, RagControllerTest.TestPropsConfig.class})
class RagControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RagService ragService;

    @TestConfiguration
    static class TestPropsConfig {
        @Bean
        RagProperties ragProperties() {
            return new RagProperties(
                    new RagProperties.Ingestion(500, 50, ChunkingStrategyType.RECURSIVE, 1, false,
                            "classpath:documents/sample.pdf", "./target/uploads",
                            20971520L, 25, 0L, 2),
                    new RagProperties.Retrieval(2, 0.0, 30),
                    new RagProperties.VectorStore(
                            VectorStoreProvider.SIMPLE,
                            new RagProperties.VectorStore.SimpleStore("./target/store.json"),
                            new RagProperties.VectorStore.Chroma("http://localhost:8000", "default_tenant",
                                    "default_database", "rag_documents", true)),
                    new RagProperties.Llm("google-genai", "google-genai", "gemini-3.5-flash-lite", "gemini-embedding-001", null),
                    new RagProperties.Security(List.of("http://localhost:8080"))
            );
        }
    }

    @Test
    @DisplayName("should return 200 with grounded answer and correlation header")
    void shouldReturnAnswer_whenAskRequestIsValid() throws Exception {
        AskResponse mockResponse = new AskResponse(
                "What are the main topics?",
                "The document explains retrieval-augmented generation.",
                List.of(new SourceChunkResponse("id-1", "sample.pdf", 2, 0, 0.89, "RAG overview")),
                "gemini-3.5-flash-lite",
                "SIMPLE",
                145L);
        when(ragService.ask(any())).thenReturn(mockResponse);

        mockMvc.perform(post(RagConstants.RAG_BASE_PATH + "/ask")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"question":"What are the main topics?","topK":2}
                                """))
                .andExpect(status().isOk())
                .andExpect(header().exists(RagConstants.CORRELATION_ID_HEADER))
                .andExpect(jsonPath("$.answer").value("The document explains retrieval-augmented generation."))
                .andExpect(jsonPath("$.sources[0].source").value("sample.pdf"));
    }

    @Test
    @DisplayName("should return RFC 7807 400 error when question is blank")
    void shouldReturn400_whenQuestionIsBlank() throws Exception {
        mockMvc.perform(post(RagConstants.RAG_BASE_PATH + "/ask")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"question":"   "}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(RagConstants.ERROR_CODE_VALIDATION))
                .andExpect(jsonPath("$.fieldErrors[0].field").value("question"))
                .andExpect(jsonPath("$.correlationId").exists());
    }

    @Test
    @DisplayName("should reject requests from disallowed Origin header")
    void shouldReturn403_whenOriginIsNotAllowed() throws Exception {
        mockMvc.perform(get(RagConstants.RAG_BASE_PATH + "/info")
                        .header("Origin", "https://evil.example.com"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(RagConstants.ERROR_CODE_FORBIDDEN_ORIGIN));
    }

    @Test
    @DisplayName("should return pipeline configuration info")
    void shouldReturnInfo_whenRequested() throws Exception {
        when(ragService.getConfiguration()).thenReturn(new RagConfigResponse(
                "google-genai", "google-genai", "gemini-3.5-flash-lite", "gemini-embedding-001",
                "SIMPLE", "RECURSIVE", 500, 50, 2, 0.0));

        mockMvc.perform(get(RagConstants.RAG_BASE_PATH + "/info"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.chatProvider").value("google-genai"))
                .andExpect(jsonPath("$.chatModel").value("gemini-3.5-flash-lite"))
                .andExpect(jsonPath("$.chunkSize").value(500));
    }

    @Test
    @DisplayName("should return RFC 7807 404 error for unknown endpoint paths")
    void shouldReturn404_whenPathDoesNotExist() throws Exception {
        mockMvc.perform(get("/api/updates"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(RagConstants.ERROR_CODE_NOT_FOUND))
                .andExpect(jsonPath("$.path").value("/api/updates"));
    }
}
