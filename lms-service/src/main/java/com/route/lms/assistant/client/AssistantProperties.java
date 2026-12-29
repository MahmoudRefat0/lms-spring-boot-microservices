package com.route.lms.assistant.client;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.net.URI;
import java.time.Duration;

// Values of app.assistant.* in application.yml.
@ConfigurationProperties("app.assistant")
public record AssistantProperties(
        URI url,
        String internalKey,
        Duration timeout,
        int questionsPerHour,
        int parallelCalls) {
}
