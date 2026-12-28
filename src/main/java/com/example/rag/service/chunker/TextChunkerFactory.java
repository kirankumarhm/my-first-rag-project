package com.example.rag.service.chunker;

import com.example.rag.exception.ValidationException;
import com.example.rag.model.ChunkingStrategyType;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

/**
 * Factory resolving the configured {@link TextChunker} strategy implementation.
 */
@Component
public class TextChunkerFactory {

    private final Map<ChunkingStrategyType, TextChunker> strategies = new EnumMap<>(ChunkingStrategyType.class);

    public TextChunkerFactory(List<TextChunker> chunkers) {
        for (TextChunker chunker : chunkers) {
            strategies.put(chunker.strategyType(), chunker);
        }
    }

    /**
     * Resolves the {@link TextChunker} matching the requested strategy type.
     *
     * @param strategyType desired chunking strategy
     * @return registered chunker implementation
     */
    public TextChunker getChunker(ChunkingStrategyType strategyType) {
        TextChunker chunker = strategies.get(strategyType);
        if (chunker == null) {
            throw new ValidationException("Unsupported chunking strategy: " + strategyType);
        }
        return chunker;
    }
}
