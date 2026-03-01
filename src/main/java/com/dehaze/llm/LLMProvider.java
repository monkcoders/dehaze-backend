package com.dehaze.llm;

import java.util.List;

/**
 * Provider-agnostic interface for LLM operations.
 * Implementations: OpenAI, Ollama, Mock.
 */
public interface LLMProvider {

    /**
     * Generate a text completion from the given prompt.
     *
     * @param systemPrompt the system/context prompt
     * @param userPrompt   the user query
     * @return generated text response
     */
    String complete(String systemPrompt, String userPrompt);

    /**
     * Generate an embedding vector for the given text.
     *
     * @param text the text to embed
     * @return float array representing the embedding
     */
    float[] embed(String text);

    /**
     * Generate embedding vectors for a batch of texts.
     *
     * @param texts list of texts to embed
     * @return list of float arrays
     */
    List<float[]> embedBatch(List<String> texts);
}
