package com.example.rag.service.loader;

import java.util.List;
import org.springframework.ai.document.Document;
import org.springframework.core.io.Resource;

/**
 * Contract for loading raw documents from a Spring {@link Resource} into structured
 * Spring AI {@link Document} instances.
 */
public interface DocumentLoader {

    /**
     * Reads and extracts page-level documents from the given resource.
     *
     * @param resource input document resource
     * @param sourceName sanitized filename stored in document metadata
     * @return non-empty list of extracted documents
     */
    List<Document> load(Resource resource, String sourceName);
}
