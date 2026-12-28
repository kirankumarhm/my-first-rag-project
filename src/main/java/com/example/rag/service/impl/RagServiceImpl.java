package com.example.rag.service.impl;

import com.example.rag.config.RagProperties;
import com.example.rag.dto.AskRequest;
import com.example.rag.dto.AskResponse;
import com.example.rag.dto.RagConfigResponse;
import com.example.rag.dto.SourceChunkResponse;
import com.example.rag.exception.IntegrationException;
import com.example.rag.exception.ServiceTimeoutException;
import com.example.rag.service.RagService;
import com.example.rag.service.VectorStoreService;
import com.example.rag.util.DocumentFormatUtils;
import com.example.rag.util.RagConstants;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.document.Document;
import org.springframework.stereotype.Service;

/**
 * Default {@link RagService} implementing the Retrieve -> Augment -> Generate chain
 * using Spring AI's {@link ChatClient} and Google Gemini.
 *
 * <p>Direct Java equivalent of Step 5 &amp; Step 6 in the freeCodeCamp Python tutorial.</p>
 */
@Service
public class RagServiceImpl implements RagService {

    private static final Logger log = LoggerFactory.getLogger(RagServiceImpl.class);

    private static final String USER_PROMPT_TEMPLATE = """
            Context:
            {context}

            Question: {question}
            Helpful Answer:""";

    private final VectorStoreService vectorStoreService;
    private final ChatClient ragChatClient;
    private final RagProperties properties;
    private final Counter queryCounter;
    private final Counter emptyRetrievalCounter;
    private final Timer queryTimer;

    public RagServiceImpl(
            VectorStoreService vectorStoreService,
            ChatClient ragChatClient,
            RagProperties properties,
            MeterRegistry meterRegistry) {
        this.vectorStoreService = vectorStoreService;
        this.ragChatClient = ragChatClient;
        this.properties = properties;
        this.queryCounter = Counter.builder(RagConstants.METRIC_QUERY_COUNT)
                .description("Total RAG question-answering requests")
                .register(meterRegistry);
        this.emptyRetrievalCounter = Counter.builder(RagConstants.METRIC_RETRIEVAL_EMPTY)
                .description("RAG queries that returned zero matching chunks")
                .register(meterRegistry);
        this.queryTimer = Timer.builder(RagConstants.METRIC_QUERY_TIMER)
                .description("End-to-end RAG query latency")
                .register(meterRegistry);
    }

    @Override
    public AskResponse ask(AskRequest request) {
        long startNanos = System.nanoTime();
        int topK = request.topK() != null ? request.topK() : properties.retrieval().topK();
        String question = request.question().trim();

        log.info("Processing RAG query (topK={})", topK);

        // Step 5a: Retrieve top-K semantically similar chunks from the vector store
        List<Document> retrievedDocs = vectorStoreService.similaritySearch(question, topK);
        if (retrievedDocs.isEmpty()) {
            emptyRetrievalCounter.increment();
        }

        // Step 5b: Stitch chunks into a single context block (equivalent to Python format_docs)
        String context = DocumentFormatUtils.formatDocs(retrievedDocs);

        // Step 6: Invoke Gemini via ChatClient with a bounded timeout guard
        String answer = invokeLlmWithTimeout(context, question);

        long latencyMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startNanos);
        queryCounter.increment();
        queryTimer.record(latencyMs, TimeUnit.MILLISECONDS);

        List<SourceChunkResponse> sources = retrievedDocs.stream()
                .map(doc -> new SourceChunkResponse(
                        doc.getId(),
                        DocumentFormatUtils.extractSource(doc),
                        DocumentFormatUtils.extractIntMetadata(doc, RagConstants.META_PAGE_NUMBER),
                        DocumentFormatUtils.extractIntMetadata(doc, RagConstants.META_CHUNK_INDEX),
                        doc.getScore(),
                        doc.getText()))
                .toList();

        log.info("Completed RAG query retrievedChunks={} latencyMs={}", sources.size(), latencyMs);

        return new AskResponse(
                question,
                answer,
                sources,
                properties.llm().chatModel(),
                properties.vectorStore().provider().name(),
                latencyMs);
    }

    @Override
    public RagConfigResponse getConfiguration() {
        return new RagConfigResponse(
                properties.llm().chatProvider(),
                properties.llm().embeddingProvider(),
                properties.llm().chatModel(),
                properties.llm().embeddingModel(),
                properties.vectorStore().provider().name(),
                properties.ingestion().strategy().name(),
                properties.ingestion().chunkSize(),
                properties.ingestion().chunkOverlap(),
                properties.retrieval().topK(),
                properties.retrieval().similarityThreshold());
    }

    private String invokeLlmWithTimeout(String context, String question) {
        int timeoutSeconds = properties.retrieval().queryTimeoutSeconds();
        CompletableFuture<String> future = CompletableFuture.supplyAsync(() ->
                ragChatClient.prompt()
                        .user(userSpec -> userSpec
                                .text(USER_PROMPT_TEMPLATE)
                                .param("context", context)
                                .param("question", question))
                        .call()
                        .content());
        try {
            String answer = future.get(timeoutSeconds, TimeUnit.SECONDS);
            return (answer == null || answer.isBlank())
                    ? "I don't know based on the provided context."
                    : answer.trim();
        } catch (TimeoutException ex) {
            future.cancel(true);
            throw new ServiceTimeoutException(
                    "LLM generation exceeded timeout of " + timeoutSeconds + " seconds", ex);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IntegrationException("LLM generation was interrupted", ex);
        } catch (ExecutionException ex) {
            Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
            throw new IntegrationException(
                    "Failed to generate answer from LLM provider '" + properties.llm().chatProvider() + "'",
                    cause);
        }
    }
}
