package com.dehaze.llm;

import com.dehaze.config.LLMConfig;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.web.reactive.function.client.WebClient;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/**
 * Ollama (local) LLM provider implementation.
 * Connects to a locally running Ollama instance for completions and embeddings.
 */
@Slf4j
public class OllamaLLMProvider implements LLMProvider {

    private final LLMConfig config;
    private final WebClient webClient;
    private final ObjectMapper objectMapper;

    public OllamaLLMProvider(LLMConfig config, ObjectMapper objectMapper, String baseUrl) {
        this.config = config;
        this.objectMapper = objectMapper;
        this.webClient = WebClient.builder()
                .baseUrl(baseUrl)
                .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .build();
    }

    @Override
    public String complete(String systemPrompt, String userPrompt) {
        ObjectNode body = objectMapper.createObjectNode();
        body.put("model", config.getModel());
        body.put("stream", false);

        ArrayNode messages = body.putArray("messages");
        messages.addObject().put("role", "system").put("content", systemPrompt);
        messages.addObject().put("role", "user").put("content", userPrompt);

        String response = webClient.post()
                .uri("/api/chat")
                .bodyValue(body.toString())
                .retrieve()
                .bodyToMono(String.class)
                .timeout(Duration.ofSeconds(config.getTimeoutSeconds()))
                .retry(config.getMaxRetries())
                .block();

        try {
            JsonNode root = objectMapper.readTree(response);
            return root.path("message").path("content").asText();
        } catch (Exception e) {
            log.error("Failed to parse Ollama completion response", e);
            throw new RuntimeException("Failed to parse Ollama response", e);
        }
    }

    @Override
    public float[] embed(String text) {
        ObjectNode body = objectMapper.createObjectNode();
        body.put("model", config.getEmbeddingModel());
        body.put("prompt", text);

        String response = webClient.post()
                .uri("/api/embeddings")
                .bodyValue(body.toString())
                .retrieve()
                .bodyToMono(String.class)
                .timeout(Duration.ofSeconds(config.getTimeoutSeconds()))
                .retry(config.getMaxRetries())
                .block();

        try {
            JsonNode root = objectMapper.readTree(response);
            JsonNode embedding = root.path("embedding");
            float[] vector = new float[embedding.size()];
            for (int i = 0; i < embedding.size(); i++) {
                vector[i] = (float) embedding.get(i).asDouble();
            }
            return vector;
        } catch (Exception e) {
            log.error("Failed to parse Ollama embedding response", e);
            throw new RuntimeException("Failed to parse Ollama embedding response", e);
        }
    }

    @Override
    public List<float[]> embedBatch(List<String> texts) {
        // Ollama doesn't support batch embedding natively — process sequentially
        List<float[]> embeddings = new ArrayList<>();
        for (String text : texts) {
            embeddings.add(embed(text));
        }
        return embeddings;
    }
}
