package com.example.rag.runner;

import com.example.rag.config.RagProperties;
import com.example.rag.model.IngestionResult;
import com.example.rag.service.DocumentIngestionService;
import com.example.rag.service.VectorStoreService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.env.Environment;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.stereotype.Component;

/**
 * Startup runner that automatically ingests the PDF configured via
 * {@code rag.ingestion.sample-resource} on first launch when auto-ingestion is enabled.
 *
 * <p>Provider-agnostic: checks whether the active embedding provider requires an API key
 * (Google Gemini, OpenAI / OpenAI-compatible) or runs keyless locally (Ollama), and
 * gracefully skips ingestion if the vector store already has persisted data or credentials
 * are missing.</p>
 */
@Component
public class SampleHandbookStartupRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(SampleHandbookStartupRunner.class);

    private final RagProperties properties;
    private final DocumentIngestionService ingestionService;
    private final VectorStoreService vectorStoreService;
    private final ResourceLoader resourceLoader;
    private final Environment environment;

    public SampleHandbookStartupRunner(
            RagProperties properties,
            DocumentIngestionService ingestionService,
            VectorStoreService vectorStoreService,
            ResourceLoader resourceLoader,
            Environment environment) {
        this.properties = properties;
        this.ingestionService = ingestionService;
        this.vectorStoreService = vectorStoreService;
        this.resourceLoader = resourceLoader;
        this.environment = environment;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!properties.ingestion().autoIngestSample()) {
            log.info("Auto-ingestion of configured startup document is disabled");
            return;
        }
        if (vectorStoreService.hasPersistedData()) {
            log.info("Vector store already contains persisted data; skipping startup document auto-ingestion");
            return;
        }
        if (!hasRequiredEmbeddingCredentials()) {
            log.warn("No API key configured for embedding provider '{}'; skipping automatic startup ingestion. "
                    + "Set AI_API_KEY (or provider-specific key), or switch to --spring.profiles.active=ollama.",
                    properties.llm().embeddingProvider());
            return;
        }

        String location = properties.ingestion().sampleResource();
        Resource sampleResource = resourceLoader.getResource(location);
        if (!sampleResource.exists()) {
            log.warn("Sample PDF resource '{}' not found; skipping auto-ingestion", location);
            return;
        }

        String sourceName = sampleResource.getFilename();
        if (sourceName == null || sourceName.isBlank()) {
            log.warn("Sample PDF resource '{}' has no filename; skipping auto-ingestion", location);
            return;
        }
        try {
            IngestionResult result = ingestionService.ingestResource(sampleResource, sourceName);
            log.info("Auto-ingested sample document '{}' ({} pages, {} chunks) into {}",
                    result.sourceName(), result.pagesRead(), result.chunksStored(), result.vectorStoreProvider());
        } catch (RuntimeException ex) {
            log.warn("Auto-ingestion of sample document '{}' failed (application will remain running): {}",
                    sourceName, ex.getMessage(), ex);
        }
    }

    private boolean hasRequiredEmbeddingCredentials() {
        String provider = properties.llm().embeddingProvider().toLowerCase();
        return switch (provider) {
            case "ollama", "test" -> true;
            case "openai" -> hasText("spring.ai.openai.api-key");
            case "google-genai" -> hasText("spring.ai.google.genai.embedding.api-key")
                    || hasText("spring.ai.google.genai.api-key");
            default -> true;
        };
    }

    private boolean hasText(String propertyName) {
        String value = environment.getProperty(propertyName);
        return value != null && !value.isBlank();
    }
}
