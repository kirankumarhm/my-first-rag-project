package com.example.rag.service.impl;

import com.example.rag.config.RagProperties;
import com.example.rag.exception.IntegrationException;
import com.example.rag.model.RetrievedChunk;
import com.example.rag.model.VectorStoreProvider;
import com.example.rag.service.VectorStoreService;
import com.example.rag.util.DocumentFormatUtils;
import com.example.rag.util.RagConstants;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.ai.retry.NonTransientAiException;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;

/**
 * Default {@link VectorStoreService} implementation supporting both local persistent
 * {@link SimpleVectorStore} and external ChromaDB transparently.
 */
@Service
public class VectorStoreServiceImpl implements VectorStoreService {

    private static final Logger log = LoggerFactory.getLogger(VectorStoreServiceImpl.class);
    private static final long INITIAL_RETRY_BACKOFF_MS = 2000L;
    private static final int MAX_ERROR_MESSAGE_LENGTH = 300;

    private final VectorStore vectorStore;
    private final RagProperties properties;

    public VectorStoreServiceImpl(VectorStore vectorStore, RagProperties properties) {
        this.vectorStore = vectorStore;
        this.properties = properties;
    }

    @Override
    public void addDocuments(List<Document> chunks) {
        if (chunks == null || chunks.isEmpty()) {
            log.debug("No chunks provided to vector store; skipping add");
            return;
        }
        int batchSize = properties.ingestion().batchSize();
        long batchDelayMs = properties.ingestion().batchDelayMs();
        int maxRetries = properties.ingestion().maxRetries();
        int totalChunks = chunks.size();
        int totalBatches = (totalChunks + batchSize - 1) / batchSize;

        for (int batchIndex = 0; batchIndex < totalBatches; batchIndex++) {
            int from = batchIndex * batchSize;
            int to = Math.min(from + batchSize, totalChunks);
            List<Document> batch = chunks.subList(from, to);

            addBatchWithRetry(batch, batchIndex + 1, totalBatches, maxRetries);
            persistIfSimpleStore();

            log.info("Stored batch {}/{} ({}/{} chunks) in {} vector store",
                    batchIndex + 1, totalBatches, to, totalChunks, properties.vectorStore().provider());

            if (batchIndex + 1 < totalBatches && batchDelayMs > 0) {
                sleepQuietly(batchDelayMs);
            }
        }
    }

    private void addBatchWithRetry(List<Document> batch, int batchNum, int totalBatches, int maxRetries) {
        long backoffMs = INITIAL_RETRY_BACKOFF_MS;
        for (int attempt = 0; attempt <= maxRetries; attempt++) {
            try {
                vectorStore.add(batch);
                return;
            } catch (NonTransientAiException ex) {
                throw new IntegrationException(
                        "Non-retryable AI error on embedding batch " + batchNum + "/" + totalBatches
                                + ": " + summarizeError(ex.getMessage()),
                        ex);
            } catch (HttpClientErrorException ex) {
                if (ex.getStatusCode().value() != HttpStatus.TOO_MANY_REQUESTS.value()) {
                    throw new IntegrationException(
                            "Non-retryable HTTP " + ex.getStatusCode().value() + " error on batch "
                                    + batchNum + "/" + totalBatches + ": " + summarizeError(ex.getMessage()),
                            ex);
                }
                if (attempt >= maxRetries) {
                    throw new IntegrationException(
                            "Rate-limited on batch " + batchNum + "/" + totalBatches
                                    + " after " + (attempt + 1) + " attempt(s): " + summarizeError(ex.getMessage()),
                            ex);
                }
                log.warn("Embedding batch {}/{} rate-limited (attempt {}/{}); retrying in {} ms. Cause: {}",
                        batchNum, totalBatches, attempt + 1, maxRetries + 1, backoffMs, summarizeError(ex.getMessage()));
                sleepQuietly(backoffMs);
                backoffMs *= 2;
            } catch (RuntimeException ex) {
                if (attempt >= maxRetries) {
                    throw new IntegrationException(
                            "Failed to store embedding batch " + batchNum + "/" + totalBatches
                                    + " after " + (attempt + 1) + " attempt(s): " + summarizeError(ex.getMessage()),
                            ex);
                }
                log.warn("Embedding batch {}/{} failed (attempt {}/{}); retrying in {} ms. Cause: {}",
                        batchNum, totalBatches, attempt + 1, maxRetries + 1, backoffMs, summarizeError(ex.getMessage()));
                sleepQuietly(backoffMs);
                backoffMs *= 2;
            }
        }
    }

    private String summarizeError(String message) {
        if (message == null || message.isBlank()) {
            return "unknown error";
        }
        String singleLine = message.replaceAll("\\s+", " ").trim();
        return singleLine.length() <= MAX_ERROR_MESSAGE_LENGTH
                ? singleLine
                : singleLine.substring(0, MAX_ERROR_MESSAGE_LENGTH) + "...";
    }

    private void sleepQuietly(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IntegrationException("Ingestion interrupted while waiting between embedding batches", ex);
        }
    }

    @Override
    public List<RetrievedChunk> search(String query, int topK) {
        return similaritySearch(query, topK).stream()
                .map(doc -> new RetrievedChunk(
                        doc.getId(),
                        doc.getText(),
                        DocumentFormatUtils.extractSource(doc),
                        DocumentFormatUtils.extractIntMetadata(doc, RagConstants.META_PAGE_NUMBER),
                        DocumentFormatUtils.extractIntMetadata(doc, RagConstants.META_CHUNK_INDEX),
                        doc.getScore()))
                .toList();
    }

    @Override
    public List<Document> similaritySearch(String query, int topK) {
        try {
            SearchRequest request = SearchRequest.builder()
                    .query(query)
                    .topK(topK)
                    .similarityThreshold(properties.retrieval().similarityThreshold())
                    .build();
            List<Document> results = vectorStore.similaritySearch(request);
            return results == null ? List.of() : results;
        } catch (RuntimeException ex) {
            throw new IntegrationException("Semantic similarity search failed", ex);
        }
    }

    @Override
    public boolean hasPersistedData() {
        if (properties.vectorStore().provider() == VectorStoreProvider.SIMPLE) {
            Path persistPath = Path.of(properties.vectorStore().simple().persistPath());
            try {
                return Files.exists(persistPath) && Files.size(persistPath) > 2;
            } catch (IOException ex) {
                log.warn("Unable to inspect SimpleVectorStore persistence file: {}", persistPath, ex);
                return false;
            }
        }
        return false;
    }

    private void persistIfSimpleStore() {
        if (vectorStore instanceof SimpleVectorStore simpleStore) {
            Path persistPath = Path.of(properties.vectorStore().simple().persistPath());
            try {
                Path parent = persistPath.getParent();
                if (parent != null) {
                    Files.createDirectories(parent);
                }
                simpleStore.save(persistPath.toFile());
                log.debug("Persisted SimpleVectorStore to {}", persistPath.toAbsolutePath());
            } catch (IOException | RuntimeException ex) {
                log.warn("Could not persist SimpleVectorStore to disk: {}", persistPath, ex);
            }
        }
    }
}
