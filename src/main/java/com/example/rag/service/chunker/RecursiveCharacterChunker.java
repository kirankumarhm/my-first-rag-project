package com.example.rag.service.chunker;

import com.example.rag.exception.ValidationException;
import com.example.rag.model.ChunkingStrategyType;
import com.example.rag.util.DocumentFormatUtils;
import com.example.rag.util.RagConstants;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.ai.document.Document;
import org.springframework.stereotype.Component;

/**
 * Java implementation of LangChain's {@code RecursiveCharacterTextSplitter}.
 *
 * <p>Attempts to split text cleanly on paragraph breaks ({@code \n\n}), then line breaks
 * ({@code \n}), sentence boundaries ({@code ". "}), spaces ({@code " "}), and finally
 * fixed character boundaries, preserving {@code chunkOverlap} characters between adjacent
 * chunks to prevent cutting ideas in half.</p>
 */
@Component
public class RecursiveCharacterChunker implements TextChunker {

    private static final List<String> SEPARATORS = List.of("\n\n", "\n", ". ", " ", "");

    @Override
    public ChunkingStrategyType strategyType() {
        return ChunkingStrategyType.RECURSIVE;
    }

    @Override
    public List<Document> chunk(List<Document> documents, int chunkSize, int chunkOverlap) {
        if (chunkSize <= 0) {
            throw new ValidationException("chunkSize must be positive");
        }
        if (chunkOverlap < 0 || chunkOverlap >= chunkSize) {
            throw new ValidationException("chunkOverlap must be >= 0 and smaller than chunkSize");
        }
        if (documents == null || documents.isEmpty()) {
            return List.of();
        }

        List<Document> result = new ArrayList<>();
        int globalChunkIndex = 0;

        for (Document doc : documents) {
            String text = doc.getText();
            if (text == null || text.isBlank()) {
                continue;
            }
            List<String> slices = splitText(text.trim(), chunkSize, chunkOverlap);
            for (String slice : slices) {
                String safeSlice = DocumentFormatUtils.sanitizeJsonText(slice);
                if (safeSlice.isBlank()) {
                    continue;
                }
                Map<String, Object> metadata = new HashMap<>(doc.getMetadata());
                metadata.put(RagConstants.META_CHUNK_INDEX, globalChunkIndex++);
                metadata.put(RagConstants.META_CHUNKER, strategyType().name());
                result.add(new Document(safeSlice, metadata));
            }
        }
        return result;
    }

    private List<String> splitText(String text, int chunkSize, int chunkOverlap) {
        if (text.length() <= chunkSize) {
            return List.of(text);
        }
        List<String> rawPieces = recursiveSplit(text, SEPARATORS, chunkSize);
        return mergeWithOverlap(rawPieces, chunkSize, chunkOverlap);
    }

    private List<String> recursiveSplit(String text, List<String> separators, int chunkSize) {
        if (text.length() <= chunkSize || separators.isEmpty()) {
            return hardSplit(text, chunkSize);
        }

        String separator = separators.get(0);
        List<String> remaining = separators.subList(1, separators.size());

        if (separator.isEmpty()) {
            return hardSplit(text, chunkSize);
        }

        if (!text.contains(separator)) {
            return recursiveSplit(text, remaining, chunkSize);
        }

        String[] parts = text.split(java.util.regex.Pattern.quote(separator));
        List<String> pieces = new ArrayList<>();
        for (int i = 0; i < parts.length; i++) {
            String part = parts[i].trim();
            if (part.isEmpty()) {
                continue;
            }
            String candidate = (separator.equals(". ") && i < parts.length - 1 && !part.endsWith("."))
                    ? part + "."
                    : part;
            if (candidate.length() <= chunkSize) {
                pieces.add(candidate);
            } else {
                pieces.addAll(recursiveSplit(candidate, remaining, chunkSize));
            }
        }
        return pieces;
    }

    private List<String> mergeWithOverlap(List<String> pieces, int chunkSize, int chunkOverlap) {
        List<String> merged = new ArrayList<>();
        StringBuilder current = new StringBuilder();

        for (String piece : pieces) {
            if (piece.isBlank()) {
                continue;
            }
            if (current.isEmpty()) {
                current.append(piece);
                continue;
            }

            if (current.length() + 1 + piece.length() <= chunkSize) {
                current.append(' ').append(piece);
            } else {
                String completed = current.toString().trim();
                merged.add(completed);

                String overlapPrefix = extractOverlap(completed, chunkOverlap);
                current.setLength(0);
                if (!overlapPrefix.isEmpty() && overlapPrefix.length() + 1 + piece.length() <= chunkSize) {
                    current.append(overlapPrefix).append(' ').append(piece);
                } else {
                    current.append(piece);
                }
            }
        }

        if (!current.isEmpty()) {
            merged.add(current.toString().trim());
        }
        return merged;
    }

    private String extractOverlap(String text, int chunkOverlap) {
        if (chunkOverlap <= 0 || text.isEmpty()) {
            return "";
        }
        int start = Math.max(0, text.length() - chunkOverlap);
        if (start > 0 && Character.isLowSurrogate(text.charAt(start))) {
            start++;
        }
        if (start >= text.length()) {
            return "";
        }
        String tail = text.substring(start).trim();
        int firstSpace = tail.indexOf(' ');
        if (start > 0 && firstSpace > 0 && firstSpace < tail.length() - 1) {
            return tail.substring(firstSpace + 1).trim();
        }
        return tail;
    }

    private List<String> hardSplit(String text, int chunkSize) {
        List<String> slices = new ArrayList<>();
        int start = 0;
        while (start < text.length()) {
            int end = Math.min(start + chunkSize, text.length());
            if (end < text.length() && Character.isHighSurrogate(text.charAt(end - 1))) {
                end--;
            }
            if (end <= start) {
                end = Math.min(start + 2, text.length());
            }
            slices.add(text.substring(start, end).trim());
            start = end;
        }
        return slices;
    }
}
