package com.dehaze.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConfigurationProperties(prefix = "dehaze.llm")
@Getter
@Setter
public class LLMConfig {
    private String provider = "mock";
    private String apiKey;
    private String model = "gpt-4o-mini";
    private String embeddingModel = "text-embedding-3-small";
    private int timeoutSeconds = 30;
    private int maxRetries = 3;
}
