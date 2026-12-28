package com.example.rag.health;

import com.example.rag.config.RagProperties;
import com.example.rag.model.VectorStoreProvider;
import java.nio.file.Files;
import java.nio.file.Path;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.stereotype.Component;

/**
 * Custom Spring Boot Actuator {@link HealthIndicator} reporting vector store backend readiness.
 */
@Component("vectorStore")
public class VectorStoreHealthIndicator implements HealthIndicator {

    private final VectorStore vectorStore;
    private final RagProperties properties;

    public VectorStoreHealthIndicator(VectorStore vectorStore, RagProperties properties) {
        this.vectorStore = vectorStore;
        this.properties = properties;
    }

    @Override
    public Health health() {
        VectorStoreProvider provider = properties.vectorStore().provider();
        if (vectorStore == null) {
            return Health.down().withDetail("provider", provider.name()).build();
        }
        if (provider == VectorStoreProvider.SIMPLE) {
            Path persistPath = Path.of(properties.vectorStore().simple().persistPath());
            return Health.up()
                    .withDetail("provider", provider.name())
                    .withDetail("persistPath", persistPath.toString())
                    .withDetail("persistedFileExists", Files.exists(persistPath))
                    .build();
        }
        return Health.up()
                .withDetail("provider", provider.name())
                .withDetail("baseUrl", properties.vectorStore().chroma().baseUrl())
                .withDetail("collection", properties.vectorStore().chroma().collectionName())
                .build();
    }
}
