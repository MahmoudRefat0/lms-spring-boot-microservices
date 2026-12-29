package com.route.lms.assistant.client;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.route.lms.common.error.ApiException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Map;

/**
 * Calls assistant-service. Every failure becomes 503 ASSISTANT_UNAVAILABLE, so the rest of the LMS keeps working.
 */
@Slf4j
@Component
public class AssistantClient {

    private final AssistantProperties properties;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    public AssistantClient(AssistantProperties properties, ObjectMapper objectMapper) {
        this.properties = properties;
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(properties.timeout())
                .build();
    }

    public String askAboutLesson(String lessonTitle, String lessonContent, String question) {
        return call(Map.of(
                "kind", "LESSON_QUESTION",
                "lessonTitle", lessonTitle,
                "lessonContent", lessonContent,
                "question", question));
    }

    public String draftFeedback(String assignmentDescription, int maxScore, String submission) {
        return call(Map.of(
                "kind", "FEEDBACK_DRAFT",
                "assignmentDescription", assignmentDescription,
                "maxScore", maxScore,
                "submission", submission));
    }

    private String call(Map<String, Object> body) {
        try {
            HttpRequest request = HttpRequest.newBuilder(properties.url().resolve("/internal/assist"))
                    .timeout(properties.timeout())
                    .header("Content-Type", "application/json")
                    .header("X-Internal-Key", properties.internalKey())
                    .POST(HttpRequest.BodyPublishers.ofByteArray(objectMapper.writeValueAsBytes(body)))
                    .build();
            HttpResponse<byte[]> response = httpClient.send(request, HttpResponse.BodyHandlers.ofByteArray());
            if (response.statusCode() != 200) {
                throw unavailable("status " + response.statusCode());
            }
            return objectMapper.readValue(response.body(), Answer.class).text();
        } catch (IOException e) {
            // Also covers the timeout and a refused connection.
            throw unavailable(e.toString());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw unavailable("interrupted");
        }
    }

    private ApiException unavailable(String reason) {
        log.warn("assistant-service call failed: {}", reason);
        return new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "ASSISTANT_UNAVAILABLE",
                "The assistant is not available right now. Please try again later.");
    }

    private record Answer(String text) {
    }
}
