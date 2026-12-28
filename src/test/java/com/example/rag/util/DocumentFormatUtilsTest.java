package com.example.rag.util;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.ai.document.Document;

class DocumentFormatUtilsTest {

    @Test
    @DisplayName("should join retrieved documents separated by blank lines")
    void shouldFormatDocuments_whenMultipleDocumentsProvided() {
        List<Document> docs = List.of(
                new Document("Chunk one.", Map.of(RagConstants.META_SOURCE, "handbook.pdf")),
                new Document("Chunk two.", Map.of(RagConstants.META_SOURCE, "handbook.pdf"))
        );

        String formatted = DocumentFormatUtils.formatDocs(docs);

        assertThat(formatted).isEqualTo("Chunk one.\n\nChunk two.");
    }

    @Test
    @DisplayName("should return fallback message when no documents were retrieved")
    void shouldReturnFallback_whenDocumentListIsEmpty() {
        assertThat(DocumentFormatUtils.formatDocs(List.of()))
                .isEqualTo(RagConstants.EMPTY_CONTEXT_FALLBACK);
    }

    @Test
    @DisplayName("should safely extract integer metadata")
    void shouldExtractIntMetadata_whenPresentAsNumberOrString() {
        Document doc = new Document("text", Map.of(
                RagConstants.META_PAGE_NUMBER, 3,
                RagConstants.META_CHUNK_INDEX, "7"
        ));

        assertThat(DocumentFormatUtils.extractIntMetadata(doc, RagConstants.META_PAGE_NUMBER)).isEqualTo(3);
        assertThat(DocumentFormatUtils.extractIntMetadata(doc, RagConstants.META_CHUNK_INDEX)).isEqualTo(7);
        assertThat(DocumentFormatUtils.extractIntMetadata(doc, "missing")).isNull();
    }

    @Test
    @DisplayName("should drop unpaired UTF-16 surrogates and control chars while keeping valid surrogate pairs")
    void shouldSanitizeJsonText_whenTextContainsLoneSurrogatesOrControlChars() {
        String raw = "Hello\u0000 \uD83DWorld \uD83D\uDD12 \uDC00End";

        String sanitized = DocumentFormatUtils.sanitizeJsonText(raw);

        assertThat(sanitized).isEqualTo("Hello World \uD83D\uDD12 End");
    }
}
