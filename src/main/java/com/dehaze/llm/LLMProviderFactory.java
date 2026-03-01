package com.dehaze.llm;

import com.dehaze.config.LLMConfig;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

/**
 * Factory configuration that selects the active LLM provider
 * based on the dehaze.llm.provider property.
 */
@Configuration
@RequiredArgsConstructor
@Slf4j
public class LLMProviderFactory {

    private final LLMConfig llmConfig;
    private final ObjectMapper objectMapper;

    @Bean
    @Primary
    public LLMProvider llmProvider(MockLLMProvider mockProvider) {
        String provider = llmConfig.getProvider();
        log.info("Configuring LLM provider: {}", provider);

        return switch (provider.toLowerCase()) {
            case "openai" -> {
                if (llmConfig.getApiKey() == null || llmConfig.getApiKey().isBlank()) {
                    log.warn("OpenAI API key not configured, falling back to mock provider");
                    yield mockProvider;
                }
                yield new OpenAILLMProvider(llmConfig, objectMapper);
            }
            case "ollama" -> new OllamaLLMProvider(llmConfig, objectMapper, "http://localhost:11434");
            default -> {
                log.info("Using mock LLM provider");
                yield mockProvider;
            }
        };
    }
}
