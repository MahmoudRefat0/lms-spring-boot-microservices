package com.route.assistant.config;

import com.google.genai.Client;
import com.google.genai.types.HttpOptions;
import com.google.genai.types.HttpRetryOptions;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.Assert;

import java.time.Duration;

/**
 * Replaces the default Gemini client, which has no timeout and tries a failed call 5 times.
 */
@Configuration
@ConditionalOnProperty(name = "spring.ai.model.chat", havingValue = "google-genai")
public class GeminiClientConfig {

    @Bean
    public Client geminiClient(@Value("${spring.ai.google.genai.api-key}") String apiKey,
                               @Value("${app.ai-timeout}") Duration timeout) {
        Assert.hasText(apiKey, "AI_API_KEY must be set");
        return Client.builder()
                .apiKey(apiKey)
                .httpOptions(HttpOptions.builder()
                        // Covers the whole call, including the second attempt.
                        .timeout((int) timeout.toMillis())
                        .retryOptions(HttpRetryOptions.builder().attempts(2).build())
                        .build())
                .build();
    }
}
