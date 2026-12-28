package com.example.rag.service.loader;

import com.example.rag.config.RagProperties;
import com.example.rag.exception.IntegrationException;
import com.example.rag.exception.ValidationException;
import com.example.rag.util.DocumentFormatUtils;
import com.example.rag.util.RagConstants;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.ai.reader.pdf.PagePdfDocumentReader;
import org.springframework.ai.reader.pdf.config.PdfDocumentReaderConfig;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;

/**
 * Apache PDFBox-backed document loader using Spring AI's {@link PagePdfDocumentReader}.
 *
 * <p>Direct Java equivalent of Python LangChain's {@code PyPDFLoader} (Step 2 of the tutorial).</p>
 */
@Component
public class PdfDocumentLoader implements DocumentLoader {

    private static final Logger log = LoggerFactory.getLogger(PdfDocumentLoader.class);

    private final RagProperties properties;

    public PdfDocumentLoader(RagProperties properties) {
        this.properties = properties;
    }

    @Override
    public List<Document> load(Resource resource, String sourceName) {
        if (resource == null || !resource.exists()) {
            throw new ValidationException("PDF resource does not exist: " + sourceName);
        }

        try {
            PdfDocumentReaderConfig config = PdfDocumentReaderConfig.builder()
                    .withPageTopMargin(0)
                    .withPagesPerDocument(properties.ingestion().pagesPerDocument())
                    .build();

            PagePdfDocumentReader reader = new PagePdfDocumentReader(resource, config);
            List<Document> rawPages = reader.get();

            List<Document> normalizedPages = new java.util.ArrayList<>();
            for (int i = 0; i < rawPages.size(); i++) {
                Document page = rawPages.get(i);
                String text = normalizeExtractedText(page.getText());
                if (text.isBlank()) {
                    continue;
                }
                Map<String, Object> metadata = new HashMap<>();
                if (page.getMetadata() != null) {
                    page.getMetadata().forEach((key, value) -> {
                        if (key != null && value != null) {
                            metadata.put(key, value);
                        }
                    });
                }
                metadata.put(RagConstants.META_SOURCE, sourceName);
                metadata.putIfAbsent(RagConstants.META_PAGE_NUMBER, i + 1);
                normalizedPages.add(new Document(text, metadata));
            }

            if (normalizedPages.isEmpty()) {
                throw new ValidationException("No extractable text found in PDF: " + sourceName);
            }

            log.info("Loaded {} non-empty page(s) from PDF '{}'", normalizedPages.size(), sourceName);
            return normalizedPages;
        } catch (ValidationException ex) {
            throw ex;
        } catch (RuntimeException ex) {
            throw new IntegrationException("Failed to parse PDF document '" + sourceName + "'", ex);
        }
    }

    /**
     * Collapses layout padding spaces inserted by PDFBox fixed-layout extraction
     * while preserving line breaks so chunking and embeddings remain clean.
     */
    private String normalizeExtractedText(String rawText) {
        if (rawText == null || rawText.isBlank()) {
            return "";
        }
        return DocumentFormatUtils.sanitizeJsonText(rawText).lines()
                .map(line -> line.replaceAll("[ \\t\\u00A0]+", " ").trim())
                .filter(line -> !line.isEmpty())
                .collect(java.util.stream.Collectors.joining("\n"));
    }
}
