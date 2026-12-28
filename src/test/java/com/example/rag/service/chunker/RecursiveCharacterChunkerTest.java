package com.example.rag.service.chunker;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.rag.exception.ValidationException;
import com.example.rag.util.RagConstants;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.ai.document.Document;

class RecursiveCharacterChunkerTest {

    private final RecursiveCharacterChunker chunker = new RecursiveCharacterChunker();

    @Test
    @DisplayName("should split long document into overlapping chunks preserving source metadata")
    void shouldSplitDocumentIntoOverlappingChunks_whenTextExceedsChunkSize() {
        String paragraph = "Full-time employees accrue 20 days of Paid Time Off per calendar year. "
                + "Unused PTO days may roll over up to a maximum of 5 days into the following year. "
                + "Employees also receive 10 paid company holidays and 10 paid sick leave days annually. "
                + "Parental leave covers 16 weeks for primary caregivers and 8 weeks for secondary caregivers.";
        Document doc = new Document(paragraph, Map.of(RagConstants.META_SOURCE, "handbook.pdf", RagConstants.META_PAGE_NUMBER, 2));

        List<Document> chunks = chunker.chunk(List.of(doc), 120, 25);

        assertThat(chunks).hasSizeGreaterThan(1);
        assertThat(chunks)
                .allSatisfy(chunk -> {
                    assertThat(chunk.getMetadata()).containsEntry(RagConstants.META_SOURCE, "handbook.pdf");
                    assertThat(chunk.getMetadata()).containsEntry(RagConstants.META_PAGE_NUMBER, 2);
                    assertThat(chunk.getMetadata()).containsEntry(RagConstants.META_CHUNKER, "RECURSIVE");
                    assertThat(chunk.getText()).isNotBlank();
                });
        assertThat(chunks.get(0).getMetadata()).containsEntry(RagConstants.META_CHUNK_INDEX, 0);
        assertThat(chunks.get(1).getMetadata()).containsEntry(RagConstants.META_CHUNK_INDEX, 1);
    }

    @Test
    @DisplayName("should return single chunk when document fits within chunkSize")
    void shouldReturnSingleChunk_whenDocumentIsSmallerThanChunkSize() {
        Document doc = new Document("Short policy text.", Map.of(RagConstants.META_SOURCE, "short.pdf"));

        List<Document> chunks = chunker.chunk(List.of(doc), 500, 50);

        assertThat(chunks).hasSize(1);
        assertThat(chunks.get(0).getText()).isEqualTo("Short policy text.");
    }

    @Test
    @DisplayName("should reject overlap greater than or equal to chunkSize")
    void shouldThrowValidationException_whenOverlapIsNotLessThanChunkSize() {
        Document doc = new Document("Sample text.", Map.of());

        assertThatThrownBy(() -> chunker.chunk(List.of(doc), 100, 100))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("chunkOverlap");
    }
}
