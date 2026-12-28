package com.example.rag.service;

import com.example.rag.model.IngestionResult;
import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

/**
 * Orchestrates the RAG data ingestion ETL pipeline: Load PDF -> Chunk -> Embed -> Store.
 *
 * <p>Corresponds to Steps 2, 3, and 4 of the freeCodeCamp RAG tutorial.</p>
 */
public interface DocumentIngestionService {

    /**
     * Validates, persists to the allowed upload directory, parses, chunks, embeds,
     * and stores an uploaded PDF file.
     *
     * @param file multipart PDF upload
     * @return ingestion result summary
     */
    IngestionResult ingestUpload(MultipartFile file);

    /**
     * Parses, chunks, embeds, and stores a PDF document from a Spring {@link Resource}
     * (such as the PDF configured via {@code rag.ingestion.sample-resource}).
     *
     * @param resource readable PDF resource
     * @param sourceName logical source filename for metadata attribution
     * @return ingestion result summary
     */
    IngestionResult ingestResource(Resource resource, String sourceName);
}
