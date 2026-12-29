package com.route.lms.config;

import com.route.lms.assistant.client.AssistantProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration
@EnableConfigurationProperties(AssistantProperties.class)
public class AssistantConfig {

    // Injected instead of calling Instant.now(), so a test can move the time forward.
    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }
}
