package com.example.rag.config;

import com.example.rag.util.RagConstants;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Web MVC configuration restricting CORS access strictly to configured origins.
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final RagProperties properties;

    public WebConfig(RagProperties properties) {
        this.properties = properties;
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        String[] origins = properties.security().allowedOrigins().toArray(String[]::new);
        registry.addMapping(RagConstants.API_V1_BASE + "/**")
                .allowedOrigins(origins)
                .allowedMethods("GET", "POST", "DELETE", "OPTIONS")
                .allowedHeaders("Content-Type", RagConstants.CORRELATION_ID_HEADER)
                .exposedHeaders(RagConstants.CORRELATION_ID_HEADER)
                .maxAge(3600);
    }
}
