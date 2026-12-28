package com.example.rag.service.impl;

import com.example.rag.config.RagProperties;
import com.example.rag.exception.IntegrationException;
import com.example.rag.exception.ValidationException;
import com.example.rag.model.IngestionResult;
import com.example.rag.service.DocumentIngestionService;
import com.example.rag.service.VectorStoreService;
import com.example.rag.service.chunker.TextChunker;
import com.example.rag.service.chunker.TextChunkerFactory;
import com.example.rag.service.loader.DocumentLoader;
import com.example.rag.util.MemoryGuardUtils;
import com.example.rag.util.PathSecurityUtils;
import com.example.rag.util.RagConstants;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.ai.document.Document;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

/**
 * Default {@link DocumentIngestionService} executing the full PDF -> Chunk -> Embed -> Store pipeline
 * with path traversal protection, heap headroom checks, MDC enrichment, and Prometheus metrics.
 */
@Service
public class DocumentIngestionServiceImpl implements DocumentIngestionService {

    private static final Logger log = LoggerFactory.getLogger(DocumentIngestionServiceImpl.class);

    private final DocumentLoader documentLoader;
    private final TextChunkerFactory chunkerFactory;
    private final VectorStoreService vectorStoreService;
    private final RagProperties properties;
    private final Counter documentsIngestedCounter;
    private final Counter chunksStoredCounter;
    private final Timer ingestionTimer;

    public DocumentIngestionServiceImpl(
            DocumentLoader documentLoader,
            TextChunkerFactory chunkerFactory,
            VectorStoreService vectorStoreService,
            RagProperties properties,
            MeterRegistry meterRegistry) {
        this.documentLoader = documentLoader;
        this.chunkerFactory = chunkerFactory;
        this.vectorStoreService = vectorStoreService;
        this.properties = properties;
        this.documentsIngestedCounter = Counter.builder(RagConstants.METRIC_INGESTION_COUNT)
                .description("Total PDF documents successfully ingested")
                .register(meterRegistry);
        this.chunksStoredCounter = Counter.builder(RagConstants.METRIC_INGESTION_CHUNKS)
                .description("Total text chunks embedded and stored")
                .register(meterRegistry);
        this.ingestionTimer = Timer.builder(RagConstants.METRIC_INGESTION_TIMER)
                .description("Duration of end-to-end document ingestion")
                .register(meterRegistry);
    }

    @Override
    public IngestionResult ingestUpload(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new ValidationException("Uploaded PDF file must not be empty");
        }
        if (file.getSize() > properties.ingestion().maxDocumentBytes()) {
            throw new ValidationException("Uploaded PDF exceeds the configured maximum size limit");
        }

        String sanitizedFilename = PathSecurityUtils.sanitizeFilename(file.getOriginalFilename());
        PathSecurityUtils.requirePdfExtension(sanitizedFilename);

        Path allowedRoot = Path.of(properties.ingestion().allowedUploadRoot());
        String storedFileName = UUID.randomUUID() + "_" + sanitizedFilename;
        Path targetPath = PathSecurityUtils.resolveInsideRoot(allowedRoot, storedFileName);

        try (InputStream inputStream = file.getInputStream()) {
            Files.copy(inputStream, targetPath, StandardCopyOption.REPLACE_EXISTING);
            return ingestResource(new FileSystemResource(targetPath), sanitizedFilename);
        } catch (IOException ex) {
            throw new IntegrationException("Failed to stage uploaded PDF safely", ex);
        } finally {
            try {
                Files.deleteIfExists(targetPath);
            } catch (IOException cleanupEx) {
                log.warn("Failed to remove staged upload file {}", targetPath, cleanupEx);
            }
        }
    }

    @Override
    public IngestionResult ingestResource(Resource resource, String sourceName) {
        String sanitizedSource = PathSecurityUtils.sanitizeFilename(sourceName);
        PathSecurityUtils.requirePdfExtension(sanitizedSource);
        MemoryGuardUtils.ensureSufficientHeap("PDF ingestion for " + sanitizedSource);

        long startNanos = System.nanoTime();
        String documentId = UUID.randomUUID().toString();
        MDC.put(RagConstants.MDC_DOCUMENT_NAME, sanitizedSource);

        try {
            log.info("Starting ingestion pipeline for document '{}' (documentId={})", sanitizedSource, documentId);

            // Step 2: Load PDF pages
            List<Document> pages = documentLoader.load(resource, sanitizedSource);

            // Step 3: Split into overlapping chunks via Strategy pattern
            int chunkSize = properties.ingestion().chunkSize();
            int chunkOverlap = properties.ingestion().chunkOverlap();
            TextChunker chunker = chunkerFactory.getChunker(properties.ingestion().strategy());
            List<Document> chunks = chunker.chunk(pages, chunkSize, chunkOverlap);

            // Enrich every chunk with logical document ID and embedding model version
            List<Document> enrichedChunks = chunks.stream()
                    .map(chunk -> enrichChunk(chunk, documentId))
                    .toList();

            // Step 4: Embed via Gemini & store in vector database
            vectorStoreService.addDocuments(enrichedChunks);

            long durationMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startNanos);
            documentsIngestedCounter.increment();
            chunksStoredCounter.increment(enrichedChunks.size());
            ingestionTimer.record(durationMs, TimeUnit.MILLISECONDS);

            log.info("Completed ingestion for '{}' pages={} chunks={} durationMs={}",
                    sanitizedSource, pages.size(), enrichedChunks.size(), durationMs);

            return new IngestionResult(
                    documentId,
                    sanitizedSource,
                    pages.size(),
                    enrichedChunks.size(),
                    chunkSize,
                    chunkOverlap,
                    properties.ingestion().strategy().name(),
                    properties.vectorStore().provider().name(),
                    Instant.now(),
                    durationMs);
        } finally {
            MDC.remove(RagConstants.MDC_DOCUMENT_NAME);
        }
    }

    private Document enrichChunk(Document chunk, String documentId) {
        Map<String, Object> metadata = new HashMap<>(chunk.getMetadata());
        metadata.put(RagConstants.META_DOCUMENT_ID, documentId);
        metadata.put(RagConstants.META_EMBEDDING_MODEL, properties.llm().embeddingModel());
        return new Document(chunk.getText(), metadata);
    }
}
