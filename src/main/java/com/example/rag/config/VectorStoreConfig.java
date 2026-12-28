package com.example.rag.config;

import java.io.File;
import java.nio.file.Path;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chroma.vectorstore.ChromaApi;
import org.springframework.ai.chroma.vectorstore.ChromaVectorStore;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/**
 * Configures the active {@link VectorStore} backend based on {@code rag.vector-store.provider}.
 *
 * <ul>
 *   <li>{@code simple} (default): Zero-infra local {@link SimpleVectorStore} with JSON persistence.</li>
 *   <li>{@code chroma}: External ChromaDB server matching the freeCodeCamp Python tutorial.</li>
 * </ul>
 */
@Configuration
public class VectorStoreConfig {

    private static final Logger log = LoggerFactory.getLogger(VectorStoreConfig.class);

    /**
     * Creates a local {@link SimpleVectorStore}, loading existing vectors from disk when present.
     */
    @Bean
    @ConditionalOnProperty(name = "rag.vector-store.provider", havingValue = "simple", matchIfMissing = true)
    public VectorStore simpleVectorStore(EmbeddingModel embeddingModel, RagProperties properties) {
        SimpleVectorStore store = SimpleVectorStore.builder(embeddingModel).build();
        Path persistPath = Path.of(properties.vectorStore().simple().persistPath());
        File persistFile = persistPath.toFile();
        if (persistFile.exists() && persistFile.length() > 0) {
            log.info("Loading persisted SimpleVectorStore from {}", persistPath.toAbsolutePath());
            store.load(persistFile);
        } else {
            log.info("Initialized fresh SimpleVectorStore (will persist to {})", persistPath.toAbsolutePath());
        }
        return store;
    }

    /**
     * Creates the {@link ChromaApi} HTTP client pointing at the configured ChromaDB instance.
     */
    @Bean
    @ConditionalOnProperty(name = "rag.vector-store.provider", havingValue = "chroma")
    public ChromaApi chromaApi(RagProperties properties) {
        String baseUrl = properties.vectorStore().chroma().baseUrl();
        log.info("Connecting ChromaApi to {}", baseUrl);
        RestClient.Builder restClientBuilder = RestClient.builder()
                .requestFactory(new SimpleClientHttpRequestFactory());
        return ChromaApi.builder()
                .baseUrl(baseUrl)
                .restClientBuilder(restClientBuilder)
                .build();
    }

    /**
     * Creates the {@link ChromaVectorStore} connected to ChromaDB.
     */
    @Bean
    @ConditionalOnProperty(name = "rag.vector-store.provider", havingValue = "chroma")
    public VectorStore chromaVectorStore(
            EmbeddingModel embeddingModel, ChromaApi chromaApi, RagProperties properties) {
        RagProperties.VectorStore.Chroma chromaProps = properties.vectorStore().chroma();
        log.info("Configuring ChromaVectorStore collection={} tenant={} database={}",
                chromaProps.collectionName(), chromaProps.tenantName(), chromaProps.databaseName());
        return ChromaVectorStore.builder(chromaApi, embeddingModel)
                .tenantName(chromaProps.tenantName())
                .databaseName(chromaProps.databaseName())
                .collectionName(chromaProps.collectionName())
                .initializeSchema(chromaProps.initializeSchema())
                .build();
    }
}
