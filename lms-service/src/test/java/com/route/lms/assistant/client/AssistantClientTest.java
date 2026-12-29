package com.route.lms.assistant.client;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.route.lms.common.error.ApiException;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Runs the real client against a small fake assistant-service.
 */
class AssistantClientTest {

    private final ObjectMapper objectMapper = new ObjectMapper();
    private HttpServer server;
    private AssistantClient client;
    private volatile String receivedKey;
    private volatile JsonNode receivedBody;

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.start();
        URI url = URI.create("http://" + server.getAddress().getAddress().getHostAddress()
                + ":" + server.getAddress().getPort());
        client = new AssistantClient(new AssistantProperties(url, "key", Duration.ofMillis(500), 10, 5), objectMapper);
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
    }

    @Test
    void sendsTheKeyAndTheQuestion() {
        respond(200, "{\"text\": \"إجابة\"}", 0);

        assertThat(client.askAboutLesson("Classes", "Text", "ليه؟")).isEqualTo("إجابة");
        assertThat(receivedKey).isEqualTo("key");
        assertThat(receivedBody.get("kind").asText()).isEqualTo("LESSON_QUESTION");
        assertThat(receivedBody.get("question").asText()).isEqualTo("ليه؟");
    }

    @Test
    void errorAnswerBecomesUnavailable() {
        respond(502, "{}", 0);
        expectUnavailable();
    }

    @Test
    void slowAnswerBecomesUnavailable() {
        respond(200, "{\"text\": \"Too late\"}", 1500);
        expectUnavailable();
    }

    @Test
    void stoppedServiceBecomesUnavailable() {
        server.stop(0);
        expectUnavailable();
    }

    private void expectUnavailable() {
        assertThatThrownBy(() -> client.draftFeedback("Write a class", 100, "class Dog { }"))
                .isInstanceOfSatisfying(ApiException.class, e -> {
                    assertThat(e.getStatus().value()).isEqualTo(503);
                    assertThat(e.getCode()).isEqualTo("ASSISTANT_UNAVAILABLE");
                });
    }

    private void respond(int status, String json, long delayMillis) {
        server.createContext("/internal/assist", exchange -> {
            receivedKey = exchange.getRequestHeaders().getFirst("X-Internal-Key");
            receivedBody = objectMapper.readTree(exchange.getRequestBody());
            try {
                Thread.sleep(delayMillis);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            byte[] body = json.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(status, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
    }
}
