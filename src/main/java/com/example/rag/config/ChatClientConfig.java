package com.example.rag.config;

import com.example.rag.util.RagConstants;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configures Spring AI's provider-agnostic {@link ChatClient} with the strict grounding
 * system prompt.
 *
 * <p>Works transparently with Google Gemini, OpenAI (and any OpenAI-compatible API such as
 * Groq, DeepSeek, OpenRouter, Mistral, Together AI, vLLM, or LM Studio), and local Ollama
 * based on {@code spring.ai.model.chat}.</p>
 */
@Configuration
public class ChatClientConfig {

    private static final Logger log = LoggerFactory.getLogger(ChatClientConfig.class);

    /**
     * Builds the shared {@link ChatClient} bean backed by whichever {@link ChatModel}
     * Spring AI auto-configured.
     *
     * <p>Omits {@code temperature} unless explicitly configured so models that deprecate
     * sampling parameters (such as Gemini 3.5/3.6) accept requests cleanly.</p>
     */
    @Bean
    public ChatClient ragChatClient(ChatModel chatModel, RagProperties properties) {
        log.info("Initializing provider-agnostic ChatClient provider={} model={}",
                properties.llm().chatProvider(), properties.llm().chatModel());

        ChatClient.Builder builder = ChatClient.builder(chatModel)
                .defaultSystem(RagConstants.DEFAULT_SYSTEM_PROMPT);

        if (properties.llm().temperature() != null) {
            builder.defaultOptions(ChatOptions.builder()
                    .temperature(properties.llm().temperature())
                    .build());
        }
        return builder.build();
    }
}
