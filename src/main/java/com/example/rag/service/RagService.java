package com.example.rag.service;

import com.example.rag.dto.AskRequest;
import com.example.rag.dto.AskResponse;
import com.example.rag.dto.RagConfigResponse;

/**
 * Orchestrates the RAG query pipeline: Retrieve -> Augment Prompt -> Generate Answer.
 *
 * <p>Corresponds to Steps 5 and 6 of the freeCodeCamp RAG tutorial.</p>
 */
public interface RagService {

    /**
     * Answers a user question grounded strictly in the top-K retrieved document chunks.
     *
     * @param request validated question request
     * @return grounded answer with cited source chunks and latency telemetry
     */
    AskResponse ask(AskRequest request);

    /**
     * Returns the active non-sensitive RAG pipeline configuration.
     *
     * @return configuration snapshot DTO
     */
    RagConfigResponse getConfiguration();
}
