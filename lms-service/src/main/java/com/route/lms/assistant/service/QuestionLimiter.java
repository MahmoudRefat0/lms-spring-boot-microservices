package com.route.lms.assistant.service;

import com.route.lms.assistant.client.AssistantProperties;
import com.route.lms.common.error.ApiException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Limits how many questions a student asks per hour. Keeps the times of the questions of the last hour.
 * The counters are in memory: a restart clears them.
 */
@Component
@RequiredArgsConstructor
public class QuestionLimiter {

    private static final Duration WINDOW = Duration.ofHours(1);

    private final AssistantProperties properties;
    private final Clock clock;
    private final Map<Long, Deque<Instant>> questions = new ConcurrentHashMap<>();

    // compute() is atomic per student, so parallel requests of the same student cannot pass the limit.
    public void countQuestion(Long studentId) {
        questions.compute(studentId, (id, previous) -> {
            Deque<Instant> times = previous == null ? new ArrayDeque<>() : previous;
            Instant now = clock.instant();
            while (!times.isEmpty() && !times.peekFirst().isAfter(now.minus(WINDOW))) {
                times.pollFirst();
            }
            if (times.size() >= properties.questionsPerHour()) {
                throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "QUESTION_LIMIT_REACHED",
                        "You can ask " + properties.questionsPerHour() + " questions per hour");
            }
            times.addLast(now);
            return times;
        });
    }
}
