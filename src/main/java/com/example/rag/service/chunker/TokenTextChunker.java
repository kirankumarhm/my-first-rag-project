package com.example.rag.service.chunker;

import com.example.rag.model.ChunkingStrategyType;
import com.example.rag.util.RagConstants;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.ai.document.Document;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.stereotype.Component;

/**
 * Token-based chunking strategy delegating to Spring AI's {@link TokenTextSplitter}.
 */
@Component
public class TokenTextChunker implements TextChunker {

    @Override
    public ChunkingStrategyType strategyType() {
        return ChunkingStrategyType.TOKEN;
    }

    @Override
    public List<Document> chunk(List<Document> documents, int chunkSize, int chunkOverlap) {
        if (documents == null || documents.isEmpty()) {
            return List.of();
        }
        TokenTextSplitter splitter = TokenTextSplitter.builder()
                .withChunkSize(chunkSize)
                .withMinChunkSizeChars(Math.max(1, chunkOverlap))
                .withKeepSeparator(true)
                .build();

        List<Document> split = splitter.apply(documents);
        List<Document> enriched = new ArrayList<>(split.size());
        for (int i = 0; i < split.size(); i++) {
            Document doc = split.get(i);
            Map<String, Object> metadata = new HashMap<>(doc.getMetadata());
            metadata.put(RagConstants.META_CHUNK_INDEX, i);
            metadata.put(RagConstants.META_CHUNKER, strategyType().name());
            enriched.add(new Document(doc.getText(), metadata));
        }
        return enriched;
    }
}
