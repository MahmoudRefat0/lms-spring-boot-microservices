package com.route.lms.assistant.service;

import com.route.lms.assistant.client.AssistantProperties;
import com.route.lms.common.error.ApiException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.net.URI;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class QuestionLimiterTest {

    private static final Instant START = Instant.parse("2027-01-01T10:00:00Z");

    private final Clock clock = mock(Clock.class);
    private final QuestionLimiter limiter = new QuestionLimiter(
            new AssistantProperties(URI.create("http://localhost"), "key", Duration.ofSeconds(1), 10, 5), clock);

    @BeforeEach
    void setTime() {
        when(clock.instant()).thenReturn(START);
    }

    @Test
    void refusesTheEleventhQuestionOfTheHour() {
        askTenTimes(1L);

        assertThatThrownBy(() -> limiter.countQuestion(1L)).isInstanceOfSatisfying(ApiException.class, e -> {
            assertThat(e.getStatus().value()).isEqualTo(429);
            assertThat(e.getCode()).isEqualTo("QUESTION_LIMIT_REACHED");
        });
        // Every student has their own counter.
        assertThatCode(() -> limiter.countQuestion(2L)).doesNotThrowAnyException();
    }

    @Test
    void allowsQuestionsAgainAfterAnHour() {
        askTenTimes(1L);

        when(clock.instant()).thenReturn(START.plus(Duration.ofMinutes(59)));
        assertThatThrownBy(() -> limiter.countQuestion(1L)).isInstanceOf(ApiException.class);

        when(clock.instant()).thenReturn(START.plus(Duration.ofHours(1)));
        assertThatCode(() -> limiter.countQuestion(1L)).doesNotThrowAnyException();
    }

    @Test
    void parallelQuestionsCannotPassTheLimit() {
        AtomicInteger allowed = new AtomicInteger();
        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            for (int i = 0; i < 100; i++) {
                executor.submit(() -> {
                    limiter.countQuestion(1L);
                    allowed.incrementAndGet();
                });
            }
        }
        assertThat(allowed).hasValue(10);
    }

    private void askTenTimes(Long student) {
        for (int i = 0; i < 10; i++) {
            limiter.countQuestion(student);
        }
    }
}
