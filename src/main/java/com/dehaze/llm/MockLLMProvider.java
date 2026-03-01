package com.dehaze.llm;

import com.dehaze.config.DehazeConfig;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Mock LLM/embedding provider for development and testing.
 * Returns deterministic placeholder responses and random unit vectors.
 */
@Component("mockLLMProvider")
@RequiredArgsConstructor
@Slf4j
public class MockLLMProvider implements LLMProvider {

    private final DehazeConfig dehazeConfig;
    private final Random random = new Random(42);

    @Override
    public String complete(String systemPrompt, String userPrompt) {
        log.debug("Mock LLM complete called. System: {}, User: {}", systemPrompt, userPrompt);
        return "Based on your scroll patterns, I recommend taking a short walk or doing some stretching. " +
                "Physical activity is a great way to break the cycle of mindless scrolling.";
    }

    @Override
    public float[] embed(String text) {
        log.debug("Mock embedding for text of length: {}", text.length());
        int dimension = dehazeConfig.getEmbedding().getDimension();
        float[] vector = new float[dimension];
        // Deterministic based on text hash for consistency
        Random seeded = new Random(text.hashCode());
        double norm = 0;
        for (int i = 0; i < dimension; i++) {
            vector[i] = (float) seeded.nextGaussian();
            norm += vector[i] * vector[i];
        }
        // Normalize to unit vector
        norm = Math.sqrt(norm);
        for (int i = 0; i < dimension; i++) {
            vector[i] /= (float) norm;
        }
        return vector;
    }

    @Override
    public List<float[]> embedBatch(List<String> texts) {
        List<float[]> embeddings = new ArrayList<>();
        for (String text : texts) {
            embeddings.add(embed(text));
        }
        return embeddings;
    }
}
