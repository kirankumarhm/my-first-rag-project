package com.example.rag.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * OpenAPI 3 / Swagger UI metadata configuration.
 */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI ragOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Spring Boot RAG API (Java / Spring AI)")
                        .version("1.0.0")
                        .description("""
                                Production-grade Spring Boot 3.5 / Java 21 implementation of the freeCodeCamp
                                article "RAG Explained Simply with a Real Project" using Spring AI,
                                Apache PDFBox, Google Gemini, and ChromaDB / SimpleVectorStore.
                                """)
                        .license(new License().name("Apache 2.0").url("https://www.apache.org/licenses/LICENSE-2.0")));
    }
}
