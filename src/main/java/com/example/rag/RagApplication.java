package com.example.rag;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * Entry point for the Spring Boot Retrieval-Augmented Generation (RAG) application.
 *
 * <p>Provides a production-grade Java 21 / Spring AI counterpart to the freeCodeCamp
 * Python tutorial ("RAG Explained Simply with a Real Project"), supporting PDF loading,
 * recursive character chunking, Google Gemini embeddings, ChromaDB or local persistent
 * vector storage, and grounded question answering.</p>
 */
@SpringBootApplication
@ConfigurationPropertiesScan
public class RagApplication {

    /**
     * Launches the Spring Boot application.
     *
     * @param args command-line arguments
     */
    public static void main(String[] args) {
        SpringApplication.run(RagApplication.class, args);
    }
}
