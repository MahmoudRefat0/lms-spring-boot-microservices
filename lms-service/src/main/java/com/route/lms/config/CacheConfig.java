package com.route.lms.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.route.lms.course.dto.CourseDetailsResponse;
import org.springframework.boot.autoconfigure.cache.RedisCacheManagerBuilderCustomizer;
import org.springframework.cache.annotation.CachingConfigurer;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.interceptor.CacheErrorHandler;
import org.springframework.cache.interceptor.LoggingCacheErrorHandler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.serializer.Jackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext.SerializationPair;

import java.time.Duration;

@Configuration
@EnableCaching
public class CacheConfig implements CachingConfigurer {

    public static final String COURSES = "courses";

    private static final Duration COURSES_TTL = Duration.ofMinutes(10);

    @Bean
    public RedisCacheManagerBuilderCustomizer coursesCache(ObjectMapper objectMapper) {
        var json = new Jackson2JsonRedisSerializer<>(objectMapper, CourseDetailsResponse.class);
        RedisCacheConfiguration courses = RedisCacheConfiguration.defaultCacheConfig()
                .entryTtl(COURSES_TTL)
                .serializeValuesWith(SerializationPair.fromSerializer(json));
        return builder -> builder
                .withCacheConfiguration(COURSES, courses)
                // Touch the cache only after the database commit. Otherwise another request
                // could read the old row and cache it again before the change is saved.
                .transactionAware();
    }

    // If Redis is down, log it and read from the database instead of failing the request.
    @Override
    public CacheErrorHandler errorHandler() {
        return new LoggingCacheErrorHandler();
    }
}
