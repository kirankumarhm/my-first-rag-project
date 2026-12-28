package com.example.rag.util;

import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;
import org.springframework.ai.document.Document;

/**
 * Stateless utility for formatting retrieved vector documents into LLM prompt context.
 *
 * <p>Direct Java equivalent of the Python {@code format_docs(docs)} helper in Step 6
 * of the freeCodeCamp RAG tutorial.</p>
 */
public final class DocumentFormatUtils {

    private DocumentFormatUtils() {
        throw new UnsupportedOperationException("Utility class cannot be instantiated");
    }

    /**
     * Joins retrieved chunk contents separated by blank lines.
     *
     * @param documents retrieved Spring AI documents
     * @return combined context text ready for prompt augmentation
     */
    public static String formatDocs(List<Document> documents) {
        if (documents == null || documents.isEmpty()) {
            return RagConstants.EMPTY_CONTEXT_FALLBACK;
        }
        String joined = documents.stream()
                .filter(Objects::nonNull)
                .map(Document::getText)
                .filter(text -> text != null && !text.isBlank())
                .map(String::trim)
                .collect(Collectors.joining(RagConstants.CONTEXT_SEPARATOR));
        return joined.isBlank() ? RagConstants.EMPTY_CONTEXT_FALLBACK : joined;
    }

    /**
     * Extracts a safe source label from document metadata.
     *
     * @param document source document
     * @return filename or {@code "unknown"} when absent
     */
    public static String extractSource(Document document) {
        if (document == null || document.getMetadata() == null) {
            return "unknown";
        }
        Object value = document.getMetadata().get(RagConstants.META_SOURCE);
        return value == null ? "unknown" : value.toString();
    }

    /**
     * Strips lone/unpaired UTF-16 surrogates and non-printable control characters
     * (keeping tabs and newlines) so downstream JSON serializers and ChromaDB's
     * strict UTF-8 JSON parser never reject extracted PDF text.
     *
     * @param input raw extracted or sliced text
     * @return UTF-8/JSON-safe text
     */
    public static String sanitizeJsonText(String input) {
        if (input == null || input.isEmpty()) {
            return "";
        }
        StringBuilder clean = new StringBuilder(input.length());
        int len = input.length();
        for (int i = 0; i < len; i++) {
            char ch = input.charAt(i);
            if (Character.isHighSurrogate(ch)) {
                if (i + 1 < len && Character.isLowSurrogate(input.charAt(i + 1))) {
                    clean.append(ch).append(input.charAt(i + 1));
                    i++;
                }
                // Drop unpaired high surrogate
            } else if (Character.isLowSurrogate(ch)) {
                // Drop unpaired low surrogate
            } else if (ch == '\n' || ch == '\r' || ch == '\t' || ch >= 0x20) {
                clean.append(ch);
            }
        }
        return clean.toString();
    }

    /**
     * Extracts an integer metadata value if present and numeric.
     *
     * @param document source document
     * @param key metadata key
     * @return integer value or {@code null} when absent or non-numeric
     */
    public static Integer extractIntMetadata(Document document, String key) {
        if (document == null || document.getMetadata() == null) {
            return null;
        }
        Object value = document.getMetadata().get(key);
        if (value instanceof Number number) {
            return number.intValue();
        }
        if (value instanceof String str) {
            try {
                return Integer.parseInt(str.trim());
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        return null;
    }
}
